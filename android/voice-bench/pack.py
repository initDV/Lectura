#!/usr/bin/env python3
"""Prepare bench-only local import packs. No gated download and no credential access."""
import argparse
import hashlib
import json
import shutil
import tempfile
from pathlib import Path
from zipfile import ZIP_DEFLATED, ZipFile

ESTELLE_SHA = '6068d9e5fa2b91c92bda8a3d874c34a3f99799cd5bef45634644b4e37febf718'
ESTELLE_ENTRY = 'models/flow_lm_main.onnx'
PHONON_REV = '87f56c5c66cf5c8bdd963b6f409a55a64760930f'
PHONON = {'config.json': 100_000, 'tokenizer.json': 2_000_000, 'model.q8.gguf': 80_000_000,
          'default-voice.safetensors': 4_000_000}


def digest(path):
    with path.open('rb') as f:
        return hashlib.file_digest(f, 'sha256').hexdigest()


def pack(output, files, package, revision, notice, **notes):
    files = dict(files)
    hashes = {name: digest(file) for name, file in files.items()}
    hashes['NOTICE.txt'] = hashlib.sha256(notice.encode()).hexdigest()
    manifest = {'format': 1, 'id': package, 'revision': revision, 'sha256': hashes, **notes}
    if output.exists():
        raise ValueError(f'Refusing to overwrite {output}.')
    output.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.NamedTemporaryFile(dir=output.parent, suffix='.part', delete=False) as part:
        pending = Path(part.name)
    try:
        with ZipFile(pending, 'w', compression=ZIP_DEFLATED, compresslevel=2) as out:
            out.writestr('manifest.json', json.dumps(manifest, sort_keys=True, ensure_ascii=False))
            out.writestr('NOTICE.txt', notice)
            for name, file in files.items():
                out.write(file, name)
        pending.replace(output)
    finally:
        pending.unlink(missing_ok=True)
    print(json.dumps(manifest, indent=2, ensure_ascii=False))
    print(f'{output.name}: {output.stat().st_size} octets ; SHA256 {digest(output)}')


def phonon(directory, output):
    files = {name: directory / name for name in PHONON}
    for name, file in files.items():
        if not file.is_file() or not 0 < file.stat().st_size <= PHONON[name]:
            raise ValueError(f'Fichier absent ou invalide : {file}.')
    with files['model.q8.gguf'].open('rb') as f:
        if f.read(4) != b'GGUF':
            raise ValueError('Le poids officiel Q8 doit être un GGUF, pas un pointeur Git LFS.')
    for name in ('config.json', 'tokenizer.json'):
        if not isinstance(json.loads(files[name].read_bytes()), dict):
            raise ValueError(f'{name} incohérent.')
    pack(output, files, 'phonon-fr', PHONON_REV,
         'Phonon 40M French et voix par défaut : Gradium. CC BY-NC 4.0.\n'
         f'Source requise : https://huggingface.co/gradium/phonon-40m-fr/tree/{PHONON_REV}\n'
         'Licence : https://creativecommons.org/licenses/by-nc/4.0/\n'
         'Archive locale sans modification des fichiers. Pas de redistribution par Lectura.\n'
         'Ne pas utiliser ce profil pour un usage commercial.\n')


def quantize(archive, output):
    if digest(archive) != ESTELLE_SHA:
        raise ValueError('Archive Estelle différente du pack épinglé dans Lectura.')
    import onnx
    from onnxruntime.quantization import QuantType, quantize_dynamic

    with tempfile.TemporaryDirectory() as work, ZipFile(archive) as base:
        d = Path(work)
        model = d / 'original.onnx'
        variant = d / 'flow_lm_main.onnx'
        # Exact, pinned archive, one literal member. No arbitrary ZIP paths.
        with base.open(ESTELLE_ENTRY) as src, model.open('wb') as dst:
            shutil.copyfileobj(src, dst)
        if model.stat().st_size != 302_364_168:
            raise ValueError('Taille inattendue du graphe principal.')
        quantize_dynamic(str(model), str(variant), op_types_to_quantize=['MatMul'],
                         per_channel=False, weight_type=QuantType.QInt8,
                         extra_options={'MatMulConstBOnly': True})
        checker = onnx.load(variant)
        integer = sum(n.op_type == 'MatMulInteger' for n in checker.graph.node)
        if integer < 6 or not 0 < variant.stat().st_size < 158_000_000:
            raise ValueError(f'Quantification inattendue : {integer} MatMulInteger ; {variant.stat().st_size} octets.')
        onnx.checker.check_model(str(variant))
        notice = ('Kyutai Pocket TTS français et Estelle · CC BY 4.0.\n'
                  'Conversion ONNX et préréglage : Okuvia / ByBrawe.\n'
                  'Source : https://github.com/ByBrawe/Okuvia-models/releases/tag/pocket-multilingual-preset-20261026\n'
                  'Lectura : modification expérimentale de flow_lm_main par quantification dynamique INT8 des MatMul à poids constants.\n'
                  'Les autres graphes, les états et le préréglage restent ceux de l’archive officielle épinglée.\n\n'
                  + base.read('VOICE_ATTRIBUTION.md').decode() + '\n' + base.read('MODEL_LICENSE.txt').decode())
        pack(output, {'flow_lm_main.onnx': variant}, 'estelle-int8', ESTELLE_SHA, notice, matmul_int8=integer)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('mode', choices=('phonon', 'estelle-int8'))
    parser.add_argument('source', type=Path, help='Official local Phonon folder or pinned Estelle ZIP')
    parser.add_argument('output', type=Path)
    args = parser.parse_args()
    (phonon if args.mode == 'phonon' else quantize)(args.source, args.output)


if __name__ == '__main__':
    main()

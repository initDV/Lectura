"""Reproduit les collections complémentaires du pilote et, sur demande, du Grand Atlas."""
import argparse
from hashlib import sha256
import json
from pathlib import Path
import subprocess
import sys
from tempfile import TemporaryDirectory

HERE = Path(__file__).resolve().parent
COLLECTIONS = HERE.parent.parent/'src/modules/atlas/collections'


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('sources', type=Path, help='Dossier extrait des archives de travail, contenant ciel/, terre/ et chimie/')
    parser.add_argument('--grand-atlas', type=Path, help='Instantanés des données de l’extension à 10 000 (sources-grand-atlas.json)')
    args = parser.parse_args()
    index = json.loads((HERE/'sources.json').read_text(encoding='utf-8'))
    for filename, meta in index.items():
        chemin = args.sources/filename
        if not chemin.is_file():
            raise SystemExit(f'Source manquante : {chemin} (voir sources.json)')
        if sha256(chemin.read_bytes()).hexdigest() != meta['sha256']:
            raise SystemExit(f'Source non conforme : {filename}')
    with TemporaryDirectory(prefix='lectura-atlas-') as temp:
        for script, path in [('geographie.py', args.sources), ('ciel.py', args.sources/'ciel')]:
            subprocess.run([sys.executable, '-B', str(HERE/script), str(path), '--out', temp], check=True)
        for script, arguments in [('atlas-elements.mjs', [args.sources/'chimie/PeriodicTableJSON.json', Path(temp)/'elements.json']),
                                  ('atlas-maths.mjs', [Path(temp)/'mathematiques.json']),
                                  ('atlas-pilote.mjs', [Path(temp)])]:
            subprocess.run(['node', str(HERE.parent/script), *map(str, arguments)], check=True)
        manifeste = json.loads((COLLECTIONS/'index.json').read_bytes())['collections']
        noms = set(manifeste[:9])
        if args.grand_atlas:
            subprocess.run([sys.executable, '-B', str(HERE/'grand-atlas.py'), str(args.grand_atlas), temp], check=True)
            noms = set(manifeste)
        if noms != {path.name for path in Path(temp).glob('*.json')}:
            raise SystemExit('Collections régénérées différentes du manifeste.')
        for nom in sorted(noms):
            if (Path(temp)/nom).read_bytes() != (COLLECTIONS/nom).read_bytes():
                raise SystemExit(f'Collection différente : {nom}')
    print(f'Les {len(noms)} collections complémentaires sont reproduites à l’octet près.')


if __name__ == '__main__':
    main()

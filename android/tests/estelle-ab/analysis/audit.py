#!/usr/bin/env python3
"""Validate the matched Android recordings and compare them without re-running synthesis."""
import argparse
import csv
import hashlib
import json
import os
from pathlib import Path
from statistics import median
import sys
from tempfile import TemporaryDirectory

sys.path.insert(0, str(Path(__file__).resolve().parents[2] / 'voice-recette'))
import quality  # noqa: E402  — shared WAV/SRT/ASR/phone checks

PROFILES = ('REFERENCE', 'PREPACK', 'INT8', 'RUST')
PHASES = ('froid', 'chaud')
INPUTS = ('voix.wav', 'voix.srt', 'reperes.json', 'source.txt', 'mesure.json')
SETTINGS = dict(REFERENCE=(4, False), PREPACK=(4, True), INT8=(2, True), RUST=(4, False))
CORPUS = 'b6844bf615bfc3eb0046f79f9fdecdfe01f77d376909b68a04d1c091d498d9f8'


def digest(data):
    return hashlib.sha256(data).hexdigest()


def read_rounds(root, plan, rounds):
    rows, dirs, equality, video = {}, {}, {}, []
    spoken = digest('\n'.join(f['parle'] for f in plan).encode('utf-8'))
    same_vm = ('boot-id', 'plateforme.txt', 'cpu-invite.txt', 'apk.sha256', 'poids-rust.json', 'rust-jni.sha256')
    vm = {file: (root/'Estelle-AB-tour-1'/file).read_bytes() for file in same_vm}
    pids = set()
    for tour in range(1, rounds+1):
        case = root/f'Estelle-AB-tour-{tour}'
        assert all((case/k).read_bytes() == value for k, value in vm.items()), 'VM or input changed'
        order = tuple((case/'ordre.txt').read_text().split())
        assert order == (PROFILES if tour == 1 else PROFILES[::-1]), order
        for profile in order:
            for phase in PHASES:
                d = case/profile/phase
                row = quality.load(d/'mesure.json')
                warm = phase == 'chaud'
                assert (row['profil'], row['phase'], row['tour']) == (profile, phase, tour), d
                assert row['avion'] and row['modele_deja_charge'] == warm, d
                assert row['phrases'] == row['verifications_levres'] == len(plan) == 100, d
                assert (row['abi'], row['api'], row['vcpu']) == ('x86_64', 31, 4), d
                assert (row['threads_par_graphe'], row['prepack']) == SETTINGS[profile], d
                assert row['corpus_sha256'] == CORPUS and row['plan_sha256'] == spoken, d
                assert row['graine_base'] == 84_973_151, d
                assert (row['chargement_ms'] == 0) if warm else (row['chargement_ms'] > 0), d
                assert 0 < row['generation_ms'] <= row['wav_pret_ms'] <= row['wav_reperes_prets_ms'] <= row['premier_son_ms'], d
                assert 0 < row['rss_base_kio'] <= row['rss_pic_kio'] and row['coupures'] == 0, d
                key = (tour, profile, phase)
                dirs[key], rows[key] = d, row
            a, b = (rows[tour,profile,p] for p in PHASES)
            assert a['pid'] == b['pid'] and a['pid'] not in pids, (tour, profile, 'pid')
            assert a['modele_id'] == b['modele_id'], (tour, profile, 'model')
            pids.add(a['pid'])
            proof = dirs[tour,profile,'chaud']
            assert (proof/'temoin.mp4').stat().st_size > 0, proof
            witness = (proof/'temoin-video.txt').read_text().strip()
            assert witness.startswith('MP4 AVC/AAC relu'), proof
            video.append(dict(tour=tour, profil=profile, controle=witness))
    assert len({r['apk_revision'] for r in rows.values()}) == 1
    for profile in PROFILES:
        assert len({r['modele_id'] for r in rows.values() if r['profil'] == profile}) == 1
        equality[profile] = matching_outputs(rows, dirs, [k for k in rows if k[1] == profile])
    for tour in range(1, rounds+1):
        assert rows[tour,'REFERENCE','froid']['modele_id'] == rows[tour,'PREPACK','froid']['modele_id']
    rust_sha = json.loads(vm['poids-rust.json'])['model.safetensors']['sha256']
    assert all(r['modele_id'] == rust_sha for r in rows.values() if r['profil'] == 'RUST')
    equality['REFERENCE_PREPACK'] = matching_outputs(rows, dirs, [k for k in rows if k[1] in ('REFERENCE','PREPACK')])
    return rows, dirs, equality, video, vm


def matching_outputs(rows, dirs, keys):
    return dict(wav=len({rows[k]['wav_sha256'] for k in keys}) == 1,
                srt=len({(dirs[k]/'voix.srt').read_bytes() for k in keys}) == 1,
                reperes=len({(dirs[k]/'reperes.json').read_bytes() for k in keys}) == 1)


def speech_checks(root, out, plan, dirs, whisper, phones):
    asr = phone = None
    if whisper:
        from faster_whisper import BatchedInferencePipeline, WhisperModel
        model = WhisperModel(str(whisper), device='cpu', compute_type='int8', cpu_threads=4, local_files_only=True)
        asr = BatchedInferencePipeline(model)
    if phones:
        import torch
        from allosaurus.app import read_recognizer
        torch.set_num_threads(2)
        phone = read_recognizer('uni2005')
        assert phone.is_available('fra'), 'Phonèmes français indisponibles'
    # Unique labels per pair, same read-only WAVs, one inference of each distinct waveform across both tours.
    with TemporaryDirectory(dir=root.parent) as tmp:
        for (tour, profile, phase), d in dirs.items():
            dest = Path(tmp)/f'{tour}-{profile}'/phase
            dest.mkdir(parents=True)
            for name in INPUTS:
                os.link(d/name, dest/name)
        quality.audit(Path(tmp), out, plan, asr, phone, None)
    heard = {(int(r['profil'].split('-',1)[0]), r['profil'].split('-',1)[1], r['phase']):r
             for r in quality.load(out/'synthese.json')}
    assert set(heard) == set(dirs) and all(r['pcm_satures'] == 0 for r in heard.values())
    return heard


def reduce(rows, heard, rounds):
    result = {}
    for p in PROFILES:
        result[p] = {}
        for phase in PHASES:
            samples = [rows[n,p,phase] for n in range(1, rounds+1)]
            refs = [rows[n,'REFERENCE',phase] for n in range(1, rounds+1)]
            diction = [heard[n,p,phase] for n in range(1, rounds+1)]
            wav = [r['wav_reperes_prets_ms'] for r in samples]
            ram = [r['rss_pic_kio'] for r in samples]
            gains = [round(100*(1-v/ref['wav_reperes_prets_ms']), 2) for v,ref in zip(wav,refs)]
            result[p][phase] = dict(
                wav_reperes_ms=wav, mediane_ms=median(wav), gain_apparie_pct=gains,
                ouverture_ms=[r['chargement_ms'] for r in samples], calcul_ms=[r['generation_ms'] for r in samples],
                premier_son_ms=[r['premier_son_ms'] for r in samples], rss_pic_kio=ram, audio_ms=[r['audio_ms'] for r in samples],
                modele_octets=samples[0]['fichiers_modele_octets'],
                nombres=[r.get('nombres_concordants') for r in diction], finales=[r.get('finales_concordantes') for r in diction],
                ecarts_mots=[r.get('asr_ecarts_mots') for r in diction], non_concordances=[
                    {k:r[k] for k in ('nombres_a_revoir','finales_a_revoir') if k in r} for r in diction])
    return result


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('root', type=Path)
    ap.add_argument('out', type=Path)
    ap.add_argument('plan', type=Path)
    ap.add_argument('--rounds', type=int, choices=(1,2), default=2)
    ap.add_argument('--whisper', type=Path)
    ap.add_argument('--phones', action='store_true')
    args = ap.parse_args()
    plan = quality.load(args.plan)
    rows, dirs, equality, video, vm = read_rounds(args.root, plan, args.rounds)
    args.out.mkdir(parents=True, exist_ok=True)
    heard = speech_checks(args.root, args.out/'diction', plan, dirs, args.whisper, args.phones)
    profile = reduce(rows, heard, args.rounds)
    evidence = dict(tours=args.rounds, n=len(rows), platform=vm['plateforme.txt'].decode(),
                    controles_visemes=sum(r['verifications_levres'] for r in rows.values()),
                    egalites=equality, videos=video, profils=profile)
    quality.write(args.out/'comparatif.json', evidence)
    quality.write(args.out/'mesures.json', list(rows.values()))
    quality.write(args.out/'diction.json', [dict(r, tour=k[0], profil=k[1]) for k,r in heard.items()])
    with (args.out/'mesures.csv').open('w', newline='', encoding='utf-8') as f:
        writer = csv.DictWriter(f, fieldnames=list(next(iter(rows.values()))))
        writer.writeheader(); writer.writerows(rows.values())
    # Keep a small proof artifact even if the full WAV archives cannot be downloaded outside Actions.
    quick = args.out/'comparatif.json'
    print(f"Contrôlé : {len(rows)} WAV/SRT/repères, {evidence['controles_visemes']} fenêtres visèmes, {len(video)} MP4 témoins. Preuve : {quick.name}.")


if __name__ == '__main__':
    main()

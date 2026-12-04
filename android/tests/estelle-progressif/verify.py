#!/usr/bin/env python3
"""Verify the final WAVs and the actual prefix/playback clock, not an extrapolated throughput."""
import hashlib
import json
from pathlib import Path
import sys

import numpy as np

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / 'voice-recette'))
import quality as q

PHASES = ('froid', 'chaud')
MODEL = 'ffeac1474140abecf1ca4d74fa0c496e7669b050e6a0ec114624fa1e6d2d6a3c'
CORPUS = 'b6844bf615bfc3eb0046f79f9fdecdfe01f77d376909b68a04d1c091d498d9f8'


def sha(data):
    return hashlib.sha256(data).hexdigest()


def player(directory, row, progressive):
    marks=q.load(directory/'reperes.json')['phrases']
    trace=q.load(directory/'trace.json')
    assert row['pcm_frames'] > 0 and row['trames_soumises'] <= row['pcm_frames'], directory
    assert row['premier_son_ms'] >= row['depart_ms'] >= 0 and row['fin_lecture_ms'] >= row['premier_son_ms'], directory
    assert sum(u['nombre'] for u in trace['underrun']) == row['underruns'], directory
    assert len(trace['pauses']) == row['pauses_protection'], directory
    assert sum(x['attente_ms'] for x in trace['pauses']) == row['attente_rebuffer_ms'], directory
    for u in trace['underrun']:
        assert 0<=u['tete_trames']<=u['envoyees_trames']+row['garde_fin_trames_soumises'], directory
    head=0
    for at, produced, sent, heard, playing in trace['lecture_ms_produit_soumis_tete_actif']:
        assert head<=heard<=sent+row['garde_fin_trames_soumises'] and sent<=produced, directory
        head=heard
    if progressive:
        assert row['trames_soumises'] == row['pcm_frames'] <= row['tete_trames'], directory
        assert sha((directory/'voix.wav').read_bytes()[44:]) == row['pcm_soumis_sha256'], directory
        assert row['fin_lecture_ms'] >= row['premier_son_ms']+row['audio_ms']-150, directory
        assert len(trace['prefixes_ms_trames_phrases']) == row['phrases'], directory
        old_at=old_frames=0
        for n, ((at, frames, phrase), mark) in enumerate(zip(trace['prefixes_ms_trames_phrases'],marks),1):
            assert old_at<=at<=row['wav_pret_ms'] and frames>old_frames and phrase==n, directory
            assert (frames*1000+12_000)//24_000 == mark['fin_ms'], directory
            old_frames,old_at=frames,at
        assert old_frames==row['pcm_frames'], directory
    else:
        assert not trace['prefixes_ms_trames_phrases'] and row['premier_son_ms']>=row['wav_reperes_prets_ms'], directory
        assert not row['depart_avant_wav'], directory
    return trace


def print_notice(title, payload):
    print(f'::notice title={title}::'+json.dumps(payload,ensure_ascii=False,separators=(',',':')))


def main(root, plan):
    spoken=sha('\n'.join(f['parle'] for f in plan).encode())
    rows={}
    equal={}
    for mode in ('complet','progressif'):
        for phase in PHASES:
            path=root/mode/phase
            r,rate,audios,_,_=q.validate(path,plan)
            assert r['mode']==mode and r['phase']==phase and r['avion'], path
            assert (r['api'],r['abi'],r['vcpu'],r['threads'],r['prepack'])==(31,'x86_64',4,2,True), path
            assert r['modele_id']==MODEL and r['corpus_sha256']==CORPUS and r['plan_sha256']==spoken, path
            assert r['modele_deja_charge']==(phase=='chaud'), path
            assert r['chargement_ms']>0 if phase=='froid' else r['chargement_ms']==0, path
            assert 0<r['generation_ms']<=r['wav_pret_ms']<=r['wav_reperes_prets_ms'], path
            assert r['rss_pic_kio']>0 and rate==24_000 and r['cpu_jusqu_livrable_ms']>0, path
            assert not any(np.any((a==32767)|(a==-32768)) for a in audios), path
            player(path,r,mode=='progressif')
            rows[mode,phase]=r
        assert rows[mode,'froid']['pid']==rows[mode,'chaud']['pid'], mode
    assert rows['complet','froid']['pid']!=rows['progressif','froid']['pid']
    for phase in PHASES:
        equal[phase]={name:(root/'complet'/phase/name).read_bytes()==(root/'progressif'/phase/name).read_bytes()
                      for name in ('voix.wav','voix.srt','reperes.json')}
    proof=root/'progressif/chaud/temoin-video.txt'
    assert proof.read_text().startswith('MP4 AVC/AAC relu') and (proof.parent/'temoin.mp4').stat().st_size>0
    stress_dir=root/'epreuves/retard'
    stress=q.load(stress_dir/'mesure.json')
    short_wave=(stress_dir/'voix.wav').read_bytes()
    short_audio=q.pcm_open(stress_dir/'voix.wav')[1]
    assert stress['phrases']==12 and stress['modele_id']==MODEL and stress['audio_ms']==(len(short_audio)*1000+12000)//24000
    assert stress['wav_sha256']==sha(short_wave) and stress['pcm_frames']==len(short_audio)
    stress_trace=player(stress_dir,stress,True)
    assert stress['pauses_protection']==1 and stress['attente_rebuffer_ms']>=500
    stop=q.load(root/'epreuves/annulation.json')
    assert stop['relance_phrases']==12 and stop['apres_premier_son'] and stop['temporaire_supprime'] and stop['ancien_wav_intact']
    assert short_wave==(root/'epreuves/relance/voix.wav').read_bytes()
    # Locate the intentional pause relative to the last committed phrase; AudioTrack heads are sampled, not microphone timestamps.
    sixth=q.load(stress_dir/'reperes.json')['phrases'][5]
    pause=stress_trace['pauses'][0]
    pos=(1000*pause['tete_trames']+12000)//24000
    pause.update(position_audio_ms=pos,dans_silence_de_raccord=sixth['parole_fin_ms']<=pos<=sixth['fin_ms'])
    platform=' ; '.join(x.strip() for x in (root/'plateforme.txt').read_text().splitlines()
                        if x.startswith(('Model name:', 'Android invité :', 'Mode avion :')))
    print_notice('Plateforme progressive',platform)
    for (mode,phase),r in rows.items(): print_notice(f'INT8 {mode} {phase}',r)
    print_notice('Résultats intégrité',dict(egalites=equal,temoin_mp4=proof.read_text().strip(),verifie=4))
    print_notice('Reprise après retard',dict(mesure=stress,pause=pause,underruns=stress_trace['underrun']))
    print_notice('Annulation et relance',stop)
    q.write(root/'comparatif.json',dict(plateforme=platform,mesures=list(rows.values()),egalites=equal,
        temoin_mp4=proof.read_text().strip(),retard=stress,pause=pause,underruns_temoins=stress_trace['underrun'],annulation=stop))


if __name__=='__main__':
    main(Path(sys.argv[1]),q.load(Path(sys.argv[2])))

#!/usr/bin/env python3
"""Audit emitted audio, not just its input text. ASR/phoneme clues are not a listening panel."""
from argparse import ArgumentParser
from bisect import bisect_right
from hashlib import sha256
from math import gcd
from pathlib import Path
import json
import re
import sys
import unicodedata
import wave

import numpy as np
from scipy.signal import resample_poly

# Prefer unambiguous, word-internal context in addition to the potential [z].
LIAISONS = {
    1: ('les enfants', 'l e', 'ɑ̃ f ɑ̃'),
    4: ('deux amis', 'd ø', 'a m i'),
    5: ('les élèves', 'l e', 'e l ɛ v'),
    9: ('anciens élèves', 's j ɛ̃', 'e l ɛ v'),
    10: ('les Alpes', 'l e', 'a l p'),
    11: ('les oignons', 'l e', 'ɔ ɲ ɔ̃'),
    26: ('grands arbres', 'ɡ ʁ ɑ̃', 'a ʁ b ʁ'),
    28: ('deux oiseaux', 'd ø', 'w a z o'),
}
NUMBERS = {
    1: 'huit heures trente', 4: 'huit heures trente', 5: 'huit heures trente', 6: 'douze virgule cinq',
    7: 'trois virgule cinquante', 8: 'quatre-vingts pour cent', 12: 'vingt et une heures quinze',
    40: 'dix heures quarante-cinq', 70: 'cinq juin', 95: 'dix-neuf heures cinq',
}
ENDINGS = (1, 2, 3, 4, 5, 9, 11, 12, 45, 60, 90, 97, 98, 99, 100)
FOCUS = sorted(set(range(1, 13)) | set(NUMBERS) | set(LIAISONS) | set(ENDINGS))


def load(path):
    return json.loads(path.read_text(encoding='utf-8'))


def write(path, data):
    path.write_text(json.dumps(data, indent=2, ensure_ascii=False)+'\n', encoding='utf-8')


def stamp(ms):
    return f'{ms//3600000:02}:{ms//60000%60:02}:{ms//1000%60:02},{ms%1000:03}'


def pcm_open(path):
    with wave.open(str(path), 'rb') as wav:
        assert wav.getsampwidth() == 2 and wav.getnchannels() == 1, path
        rate, frames = wav.getframerate(), wav.getnframes()
        audio = np.frombuffer(wav.readframes(frames), dtype='<i2')
        assert len(audio) == frames, path
    return rate, audio


def pcm_write(path, rate, audio):
    with wave.open(str(path), 'wb') as wav:
        wav.setparams((1, 2, rate, 0, 'NONE', 'not compressed'))
        wav.writeframes(audio.astype('<i2').tobytes())


def validate(directory, plan):
    meta = load(directory/'mesure.json')
    manifest = load(directory/'reperes.json')
    source = (directory/'source.txt').read_text(encoding='utf-8').rstrip('\n')
    frames = manifest['phrases']
    assert len(frames) == len(plan) == meta['phrases'] == 100, directory
    if 'corpus_sha256' in meta:
        assert meta['avion'] and sha256(source.encode()).hexdigest() == meta['corpus_sha256'], directory
    wave_path = directory/'voix.wav'
    assert sha256(wave_path.read_bytes()).hexdigest() == meta['wav_sha256'], directory
    rate, audio = pcm_open(wave_path)
    assert rate == meta['taux_hz'] and (len(audio)*1000 + rate//2)//rate == meta['audio_ms'], directory
    assert meta.get('pcm_frames', len(audio)) == len(audio), directory
    assert frames[-1]['fin_ms'] == meta['audio_ms'], directory
    blocks = (directory/'voix.srt').read_text(encoding='utf-8').strip().split('\n\n')
    assert len(blocks) == 100, directory
    text16 = source.encode('utf-16-le')
    audios, metrics = [], []
    prev = 0
    for n, (m, expected, block) in enumerate(zip(frames, plan, blocks), 1):
        start, speech, end = (m[k] for k in ('debut_ms', 'parole_fin_ms', 'fin_ms'))
        a, b = (m[k] for k in ('debut_source_utf16', 'fin_source_utf16'))
        assert all(m[k] == expected[k] for k in ('debut_source_utf16', 'fin_source_utf16')), (directory, n)
        assert start == prev and start < speech <= end, (directory, n)
        assert text16[2*a:2*b].decode('utf-16-le') == expected['texte'], (directory, n)
        assert block.split('\n', 2) == [str(n), f'{stamp(start)} --> {stamp(speech)}', expected['texte']], (directory, n, block)
        gap = audio[(speech+2)*rate//1000:(end-2)*rate//1000] if end-speech>4 else []
        assert not np.any(gap), (directory, n, 'silence de raccord mal calé')
        samples = audio[start*rate//1000:speech*rate//1000]
        # Timing windows are rounded to ms; margin in gap checks, not hidden alignment precision.
        scale = samples.astype(np.float32)/32768
        amplitude = np.abs(scale)
        assert float(np.max(amplitude)) > .003, (directory, n, 'phrase inaudible')
        rms = np.sqrt(np.mean(scale**2))
        tail = scale[-int(.030*rate):]
        metrics.append({'phrase': n, 'duree_ms': speech-start, 'pause_ms': end-speech,
                        'rms_dbfs': round(float(20*np.log10(rms)), 1),
                        'fin_30ms_rms_dbfs': round(float(20*np.log10(max(1e-8, np.sqrt(np.mean(tail**2))))), 1)})
        audios.append(samples)
        prev = end
    atlas = manifest.get('atlas', [])
    assert all(0 <= w['debut_ms'] < w['fin_ms'] <= prev for w in atlas), directory
    if 'atlas_fenetres' in meta:
        assert len(atlas) == meta['atlas_fenetres'] and any('prisme' in w['id'] for w in atlas), directory
    return meta, rate, audios, metrics, atlas


def words(text):
    text = unicodedata.normalize('NFD', text.casefold())
    text = ''.join(c for c in text if not unicodedata.combining(c))
    # Unify only the annotated numbers' commonplace orthographic variants, not a wrong value.
    substitutions = (
        (r'\b0?8\s*(?:h(?:eures?)?|:)\s*30\b', 'huit heures trente'),
        (r'\b21\s*(?:h(?:eures?)?|:)\s*15\b', 'vingt et une heures quinze'),
        (r'\b10\s*(?:h(?:eures?)?|:)\s*45\b', 'dix heures quarante cinq'),
        (r'\b19\s*(?:h(?:eures?)?|:)\s*0?5\b', 'dix neuf heures cinq'),
        (r'\b12[.,]5\b', 'douze virgule cinq'), (r'\b3[.,]50\b', 'trois virgule cinquante'),
        (r'\b80\s*(?:%|pour\s+cent)', 'quatre vingts pour cent'), (r'\b5 juin\b', 'cinq juin'),
        (r'\bquatre[- ]vingt\b', 'quatre vingts'), (r'\bhuit heure\b', 'huit heures'),
    )
    for pattern, replacement in substitutions:
        text = re.sub(pattern, replacement, text)
    return re.findall(r'[^\W_]+', text)


def distance(a, b):
    prev = list(range(len(b)+1))
    for i, left in enumerate(a, 1):
        row = [i]
        for j, right in enumerate(b, 1):
            row.append(min(row[-1]+1, prev[j]+1, prev[j-1]+(left != right)))
        prev = row
    return prev[-1]


def has(a, b):
    return any(a[i:i+len(b)] == b for i in range(len(a)-len(b)+1))


def transcribe(asr, rate, audios):
    d = gcd(rate, 16000)
    parts, spans = [], []
    offset = 0
    for samples in audios:
        mono = resample_poly(samples.astype(np.float32)/32768., 16_000//d, rate//d)
        mono = np.pad(mono, (800, 1600))  # recognition only; not the evaluated WAV's timeline
        assert len(mono)<29*16_000
        parts.append(mono)
        spans.append(dict(start=offset/16_000, end=(offset+len(mono))/16_000))
        offset += len(mono)
    starts = [s['start'] for s in spans]
    transcriptions = [[] for _ in starts]
    segments, _ = asr.transcribe(np.concatenate(parts), language='fr', batch_size=8, beam_size=4,
                                  without_timestamps=True, clip_timestamps=spans, vad_filter=False,
                                  max_new_tokens=112, temperature=0.)
    for seg in segments:
        at = bisect_right(starts, seg.start+.002)-1
        assert at>=0 and seg.start < spans[at]['end']+.002
        transcriptions[at].append(seg.text.strip())
    return [' '.join(parts).strip() for parts in transcriptions]


def canonical_phones(tokens):
    mapping = {'ã':'ɑ̃', 'ã':'ɑ̃', 'ɑ':'a', 'ɑ̃':'ɑ̃', 'g':'ɡ', 'ʀ':'ʁ', 'e':'e', 'ɛ':'e',
               'œ':'ø', 'ɛ̃':'ɛ̃', 'ẽ':'ɛ̃', 'õ':'ɔ̃', 'õ':'ɔ̃', 'ɔ':'o', 'ɣ':'ʁ', 'r':'ʁ'}
    converted = (unicodedata.normalize('NFD', c).strip('ːˑ') for c in tokens.split())
    return [mapping.get(c,c) for c in converted]


def phone_test(phones, left, right):
    seq, a, b = map(canonical_phones, (phones, left, right))
    with_z, without = has(seq, a+['z']+b), has(seq, a+b)
    return 'indice /z/' if with_z and not without else 'indice sans /z/' if without and not with_z else 'indéterminé'


def audit(root, out, plan, asr, phone, filter_ids):
    seen, records, refs = {}, [], {}
    for directory in sorted(p.parent for p in root.glob('**/mesure.json')):
        label = directory.parent.name.removeprefix('Recette-Android-')
        if filter_ids and label not in filter_ids:
            continue
        phase=directory.name
        meta, rate, audios, metrics, atlas = validate(directory, plan)
        key=meta['wav_sha256']
        evidence=out/label/phase
        evidence.mkdir(parents=True, exist_ok=True)
        excerpts = []
        for n in FOCUS:
            excerpts.extend((audios[n-1], np.zeros(round(rate*.55), dtype='<i2')))
        pcm_write(evidence/'extraits.wav', rate, np.concatenate(excerpts))
        peak = max(int(np.max(np.abs(a.astype(np.int32)))) for a in audios)
        clipping = sum(int(np.count_nonzero((a>=32767)|(a<=-32768))) for a in audios)
        transcripts, phones = seen.get(key,(None,None))
        if asr is not None and transcripts is None:
            transcripts=transcribe(asr, rate, audios)
        if phone is not None and phones is None:
            phones = {}
            tmp=evidence/'liaison-travail.wav'
            for n in LIAISONS:
                pcm_write(tmp, rate, audios[n-1])
                phones[n]=phone.recognize(str(tmp), lang_id='fra')
            tmp.unlink()
        seen[key]=transcripts, phones
        summary = dict(profil=label, phase=phase, wav_sha256=key, segments=100, srt=100, atlas=len(atlas),
                       duree_audio_ms=meta['audio_ms'], pcm_pic=peak, pcm_satures=clipping)
        out_data = {'mesure': meta, 'extraits_phrases': FOCUS, 'rms': metrics, 'atlas': atlas}
        if transcripts is not None:
            numbers, tails, errors = {}, {}, []
            for n, (target, hyp) in enumerate(zip(plan, transcripts), 1):
                expected, read = words(target['parle']), words(hyp)
                # Some technical words are spelled out by the lexicon, while ASR prefers their original spelling.
                original = words(target['texte'])
                err = min(distance(expected,read), distance(original,read))
                errors.append({'phrase':n,'texte':target['texte'],'entree_moteur':target['parle'],'asr':hyp,
                               'ecart_mots':err, 'nombre_mots_reference':len(expected)})
                if n in NUMBERS:
                    numbers[n]={'valeur_attendue':NUMBERS[n],'asr':hyp,'concorde':has(read,words(NUMBERS[n]))}
                if n in ENDINGS:
                    tails[n]={'dernier_mot_attendu':expected[-1],'asr':hyp,'concorde':bool(read and read[-1] in (expected[-1],original[-1]))}
            summary.update(asr_ecarts_mots=sum(r['ecart_mots'] for r in errors),
                           mots_reference=sum(r['nombre_mots_reference'] for r in errors),
                           heures_8h30=[numbers[n]['asr'] for n in (1,4,5)],
                           nombres_concordants=sum(x['concorde'] for x in numbers.values()),
                           finales_concordantes=sum(x['concorde'] for x in tails.values()),
                           nombres_a_revoir={n:x['asr'] for n,x in numbers.items() if not x['concorde']},
                           finales_a_revoir={n:x['asr'] for n,x in tails.items() if not x['concorde']})
            out_data.update(asr=errors, nombres=numbers, finales=tails)
        if phones is not None:
            liaisons = {n:{'texte':hit[0], 'phones':phones[n], 'test':phone_test(phones[n],hit[1],hit[2])} for n,hit in LIAISONS.items()}
            summary['liaisons']={x['texte']:x['test'] for x in liaisons.values()}
            out_data['liaisons']=liaisons
        write(evidence/'controle.json',out_data)
        records.append(summary)
        refs[label,phase]=(key, (directory/'reperes.json').read_bytes(), (directory/'voix.srt').read_bytes())
        title='ASR 100' if asr is not None else 'Liaisons 100' if phone is not None else 'WAV 100'
        print(f'::notice title={title} {label} {phase}::{json.dumps(summary, ensure_ascii=False, separators=(",",":"))}', flush=True)
    assert records, f'Aucun WAV exploitable dans {root}'
    if filter_ids:
        assert set(filter_ids)=={r['profil'] for r in records}, [r['profil'] for r in records]
    checks=[]
    for ref, other in [('REFERENCE','PROGRESSIVE'),('REFERENCE-2C','PROGRESSIVE-2C')]:
        for phase in ('froid','chaud'):
            a,b=refs.get((ref,phase)),refs.get((other,phase))
            if a and b:
                result=dict(profils=[ref,other],phase=phase,meme_wav_sha256=a[0]==b[0],memes_reperes=a[1]==b[1],meme_srt=a[2]==b[2])
                checks.append(result)
                print(f'::notice title=WAV progressif vs référence::'+json.dumps(result, ensure_ascii=False), flush=True)
    write(out/'synthese.json',records)
    write(out/'comparaisons.json',checks)


def main():
    parser=ArgumentParser()
    parser.add_argument('root',type=Path)
    parser.add_argument('out',type=Path)
    parser.add_argument('plan',type=Path)
    parser.add_argument('--profils',nargs='*')
    parser.add_argument('--whisper',type=Path)
    parser.add_argument('--allosaurus',action='store_true')
    opt=parser.parse_args()
    opt.out.mkdir(parents=True,exist_ok=True)
    plan=load(opt.plan)
    asr=phone=None
    if opt.whisper:
        from faster_whisper import BatchedInferencePipeline, WhisperModel
        asr=BatchedInferencePipeline(WhisperModel(str(opt.whisper),device='cpu',compute_type='int8',cpu_threads=4,local_files_only=True))
    if opt.allosaurus:
        import torch
        from allosaurus.app import read_recognizer
        torch.set_num_threads(2)
        phone=read_recognizer('uni2005')
        assert phone.is_available('fra'), 'Inventaire phonétique français indisponible'
    audit(opt.root,opt.out,plan,asr,phone,opt.profils)


if __name__=='__main__':
    main()

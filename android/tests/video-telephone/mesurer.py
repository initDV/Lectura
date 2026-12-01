#!/usr/bin/env python3
"""Contrôle une prise Lectura originale. Requiert Python 3, FFmpeg et FFprobe."""
import argparse
from fractions import Fraction
from hashlib import sha256
import json
import math
from pathlib import Path
import re
import subprocess
import sys

DIMENSIONS = {('hd', '9:16'): (720, 1280), ('hd', '16:9'): (1280, 720),
              ('4k', '9:16'): (2160, 3840), ('4k', '16:9'): (3840, 2160)}


def executer(*args):
    return subprocess.run(args, capture_output=True, text=True, check=True, timeout=300)


def sonde(fichier, *args):
    resultat = executer('ffprobe', '-v', 'error', *args, '-of', 'json', str(fichier))
    # FFprobe peut signaler une trame indécodable sans code de retour non nul.
    if resultat.stderr.strip():
        raise ValueError(resultat.stderr.strip())
    return json.loads(resultat.stdout)


def mesurer_cadence(pts, base):
    """PTS des images décodées, dans l'ordre de présentation (pas r_frame_rate)."""
    if len(pts) < 2 or base <= 0:
        raise ValueError('Pas assez d’images horodatées pour mesurer la cadence.')
    pas = [b - a for a, b in zip(pts, pts[1:])]
    if min(pas) <= 0:
        raise ValueError('Les PTS des images ne sont pas strictement croissants.')
    duree = (pts[-1] - pts[0]) * base
    fps = len(pas) / duree
    p95 = sorted(pas)[math.ceil(.95 * len(pas)) - 1] * base * 1000
    maxi = max(pas) * base * 1000
    if duree < 10:
        statut = 'prise_trop_courte'
    elif 29 <= fps <= 31 and p95 <= 37 and maxi <= 70:
        statut = 'objectif_tenu'
    else:
        statut = 'objectif_non_tenu'
    return {
        'images_decodees': len(pts),
        'premier_pts_s': round(float(pts[0] * base), 4),
        'dernier_pts_s': round(float(pts[-1] * base), 4),
        'fenetre_pts_s': round(float(duree), 4),
        'images_par_seconde_pts': round(float(fps), 3),
        'delai_p95_ms': round(float(p95), 3),
        'delai_max_ms': round(float(maxi), 3),
        'objectif_30': statut,
    }


def inspecter(fichier, dimensions):
    meta = sonde(fichier, '-show_streams', '-show_format')
    pistes = meta['streams']
    videos = [p for p in pistes if p['codec_type'] == 'video']
    audios = [p for p in pistes if p['codec_type'] == 'audio']
    if len(videos) != 1 or len(audios) != 1:
        raise ValueError('Une piste vidéo et une piste audio sont nécessaires (utiliser le WAV témoin).')
    v, a = videos[0], audios[0]
    largeur, hauteur = v['width'], v['height']
    if (largeur, hauteur) != dimensions:
        raise ValueError(f'{largeur} × {hauteur} codés, {dimensions[0]} × {dimensions[1]} attendus : résolution ou ratio différent.')
    rotation = [v.get('tags', {}).get('rotate', 0), *(d.get('rotation', 0) for d in v.get('side_data_list', []))]
    if any(float(angle) % 360 != 0 for angle in rotation):
        raise ValueError('Les dimensions doivent être natives, sans rotation ajoutée dans le conteneur.')
    types = set(meta['format']['format_name'].split(','))
    if 'mp4' in types and v['codec_name'] in ('h264', 'hevc') and a['codec_name'] == 'aac':
        conteneur = 'mp4'
    elif 'webm' in types and v['codec_name'] in ('vp8', 'vp9') and a['codec_name'] == 'opus':
        conteneur = 'webm'
    else:
        raise ValueError('Codecs ou conteneur inattendus pour une prise Lectura.')
    trames = sonde(fichier, '-select_streams', 'v:0', '-show_frames', '-show_entries', 'frame=pts').get('frames', [])
    if any('pts' not in frame for frame in trames):
        raise ValueError('Une image décodée n’a pas de PTS dans le fichier.')
    cadence = mesurer_cadence([int(frame['pts']) for frame in trames], Fraction(v['time_base']))

    # Décode toute la piste audio et ne garde que ses niveaux, pas de PCM ni de fichier modifié.
    niveaux = executer('ffmpeg', '-hide_banner', '-nostdin', '-v', 'info', '-xerror', '-i', str(fichier),
                       '-map', '0:a:0', '-af', 'volumedetect', '-f', 'null', '-').stderr
    pic = re.search(r'max_volume:\s*(-?\d+(?:\.\d+)?) dB', niveaux)
    compte = re.search(r'n_samples:\s*(\d+)', niveaux)
    if not compte or int(compte[1]) == 0 or not pic or float(pic[1]) <= -55:
        raise ValueError('La piste audio du témoin est vide ou trop faible (crête ≤ −55 dBFS).')
    hz, canaux = int(a['sample_rate']), int(a['channels'])
    empreinte = sha256()
    with fichier.open('rb') as f:
        for bloc in iter(lambda: f.read(1 << 20), b''):
            empreinte.update(bloc)
    return {
        'fichier': fichier.name,
        'sha256': empreinte.hexdigest(),
        'octets': fichier.stat().st_size,
        'conteneur': conteneur,
        'video': {'codec': v['codec_name'], 'largeur': largeur, 'hauteur': hauteur,
                  'avg_frame_rate_conteneur': v.get('avg_frame_rate'), **cadence},
        'audio': {'codec': a['codec_name'], 'echantillons_decodes_tous_canaux': int(compte[1]),
                  'hz': hz, 'canaux': canaux, 'secondes_decodees': round(int(compte[1]) / (hz * canaux), 4),
                  'crete_dbfs': float(pic[1])},
        'preuve': 'Dimensions, décodage, son et cadence du fichier ; ni fluidité de l’aperçu ni synchronisation perceptuelle.',
    }


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('prise', type=Path, help='MP4 ou WebM original sorti de Lectura')
    parser.add_argument('--qualite', choices=('hd', '4k'), required=True)
    parser.add_argument('--ratio', choices=('9:16', '16:9'), required=True)
    parser.add_argument('--exiger-30', action='store_true', help='Code 2 si la prise ne tient pas le seuil de cadence ou dure moins de 10 s.')
    args = parser.parse_args()
    try:
        fichier = args.prise.resolve(strict=True)
        if not fichier.is_file():
            raise ValueError('Indiquer un fichier MP4 ou WebM.')
        rapport = inspecter(fichier, DIMENSIONS[args.qualite, args.ratio])
    except (ValueError, OSError, KeyError, subprocess.SubprocessError) as err:
        detail = err.stderr.strip() if isinstance(err, subprocess.CalledProcessError) and err.stderr else str(err)
        print(f'Prise non validée : {detail}', file=sys.stderr)
        return 1
    print(json.dumps(rapport, ensure_ascii=False, indent=2))
    return 2 if args.exiger_30 and rapport['video']['objectif_30'] != 'objectif_tenu' else 0


if __name__ == '__main__':
    sys.exit(main())

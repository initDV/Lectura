#!/usr/bin/env python3
"""Vérifie l’archive Kokoro int8 (sherpa-onnx, tts-models) avant d’accepter un nouveau fichier.

Entrées (variables d’environnement) :
  ARCHIVE         chemin du .tar.bz2 téléchargé
  SHA_ATTENDU     SHA-256 annoncé par GitHub pour l’asset (vérifié ici indépendamment)
  OCTETS_ATTENDUS taille annoncée par GitHub
  RAPPORT         chemin du rapport JSON à écrire
  WAV_DIR         dossier des échantillons WAV à écrire

Contrôles :
  1. taille et SHA-256 de l’archive = valeurs annoncées ;
  2. fichiers annexes (voices.bin, tokens.txt, LICENSE, README.md) = tailles de l’ancienne archive épinglée ;
  3. model.int8.onnx = taille annoncée par la PR #4603 de sherpa-onnx (114 260 535 octets), sinon « changement inattendu » ;
  4. LICENSE = Apache License 2.0 ;
  5. synthèse réelle (sherpa-onnx Python) : audio fini, non silencieux, pas de NaN ;
     tonalités parasites 4,8 kHz et 9,6 kHz mesurées comme dans l’issue #4590 (seuil 12 dB, ancien int8 : 16 à 24 dB).
Aucun résultat n’est écrit ailleurs que dans RAPPORT et WAV_DIR.
"""
import hashlib
import json
import os
import sys
import tarfile
import wave

import numpy as np

ANCIENNES_TAILLES = {"voices.bin": 28200960, "tokens.txt": 687, "LICENSE": 11358, "README.md": 730}
TAILLE_MODELE_PR4603 = 114260535
ANCIEN_MODELE = 114202993
SEUIL_TONALITE_DB = 12.0
LOCUTEURS = [0, 3, 16, 27]
PHRASE = ("Hello. This is a short test of the voice. The last train left at midnight, "
          "and nobody noticed the light in the window.")


def annoter(niveau, message):
    """Annotation GitHub lisible par l’API (les journaux et artefacts ne sont pas toujours accessibles)."""
    message = str(message).replace("%", "%25").replace("\r", "%0D").replace("\n", "%0A")
    print(f"::{niveau} title=Vérification Kokoro::{message}")


def sha256(chemin):
    h = hashlib.sha256()
    with open(chemin, "rb") as f:
        for bloc in iter(lambda: f.read(1 << 20), b""):
            h.update(bloc)
    return h.hexdigest()


def tonalites(samples, sr, freqs=(4800, 9600), nfft=2048, hop=512):
    """Pour chaque fréquence : médiane, sur les trames voisées, de l’écart (dB) entre la case et les cases voisines."""
    fenetre = np.hanning(nfft)
    resultats = {}
    trames = []
    for debut in range(0, len(samples) - nfft, hop):
        bloc = samples[debut:debut + nfft].astype(np.float64)
        if np.sqrt(np.mean(bloc ** 2)) < 0.01:
            continue  # trame silencieuse : pas de voix
        spectre = 10 * np.log10(np.abs(np.fft.rfft(bloc * fenetre)) ** 2 + 1e-12)
        trames.append(spectre)
    if not trames:
        return None
    spectres = np.array(trames)
    for f in freqs:
        k = int(round(f * nfft / sr))
        ecarts = []
        for s in spectres:
            voisins = np.concatenate([s[k - 40:k - 10], s[k + 10:k + 40]])
            ecarts.append(s[k] - np.median(voisins))
        resultats[str(f)] = round(float(np.median(ecarts)), 2)
    resultats["trames_voisees"] = len(trames)
    return resultats


def main():
    archive = os.environ["ARCHIVE"]
    rapport = {"erreurs": [], "avertissements": [], "fichiers": {}}

    taille = os.path.getsize(archive)
    empreinte = sha256(archive)
    rapport["archive"] = {"octets": taille, "sha256": empreinte}
    if str(taille) != os.environ["OCTETS_ATTENDUS"]:
        rapport["erreurs"].append(f"taille {taille} ≠ annoncée {os.environ['OCTETS_ATTENDUS']}")
    if empreinte != os.environ["SHA_ATTENDU"]:
        rapport["erreurs"].append(f"SHA-256 {empreinte} ≠ annoncé {os.environ['SHA_ATTENDU']}")

    dossier = os.path.join(os.path.dirname(archive), "extrait")
    os.makedirs(dossier, exist_ok=True)
    try:
        with tarfile.open(archive, "r:bz2") as tar:
            membres = tar.getmembers()
            for m in membres:
                if m.issym() or m.islnk() or m.name.startswith("/") or ".." in m.name.split("/"):
                    rapport["erreurs"].append(f"membre refusé : {m.name}")
            tar.extractall(dossier, members=[m for m in membres if not (m.issym() or m.islnk())])
            rapport["membres"] = len(membres)
    except Exception as e:
        rapport["erreurs"].append(f"extraction : {type(e).__name__} : {e}")

    racine = os.path.join(dossier, "kokoro-int8-multi-lang-v1_0")
    for base, _, noms in os.walk(racine):
        for nom in noms:
            chemin = os.path.join(base, nom)
            rel = os.path.relpath(chemin, racine)
            rapport["fichiers"][rel] = {"octets": os.path.getsize(chemin)}
            if rel.count("/") == 0 and rel in ANCIENNES_TAILLES:
                t = os.path.getsize(chemin)
                if t != ANCIENNES_TAILLES[rel]:
                    rapport["erreurs"].append(f"{rel} : {t} octets ≠ ancienne archive {ANCIENNES_TAILLES[rel]}")

    modele = os.path.join(racine, "model.int8.onnx")
    if not os.path.isfile(modele):
        rapport["erreurs"].append("model.int8.onnx absent")
    else:
        t = os.path.getsize(modele)
        rapport["modele"] = {"octets": t, "sha256": sha256(modele)}
        if t != TAILLE_MODELE_PR4603:
            rapport["erreurs"].append(
                f"model.int8.onnx : {t} octets, la PR #4603 annonce {TAILLE_MODELE_PR4603} (ancien : {ANCIEN_MODELE})")

    licence = os.path.join(racine, "LICENSE")
    if os.path.isfile(licence):
        texte = open(licence, encoding="utf-8", errors="replace").read()
        rapport["licence"] = {"apache_2_0": "Apache License" in texte and "Version 2.0" in texte,
                              "sha256": sha256(licence)}
        if not rapport["licence"]["apache_2_0"]:
            rapport["erreurs"].append("LICENSE n’est pas Apache-2.0")

    # Synthèse réelle
    try:
        import sherpa_onnx
        lexiques = [os.path.join(racine, n) for n in ("lexicon-us-en.txt", "lexicon-zh.txt") if os.path.isfile(os.path.join(racine, n))]
        dict_dir = os.path.join(racine, "dict")
        cfg = sherpa_onnx.OfflineTtsConfig(
            model=sherpa_onnx.OfflineTtsModelConfig(
                kokoro=sherpa_onnx.OfflineTtsKokoroModelConfig(
                    model=modele,
                    voices=os.path.join(racine, "voices.bin"),
                    tokens=os.path.join(racine, "tokens.txt"),
                    data_dir=os.path.join(racine, "espeak-ng-data"),
                    lexicon=",".join(lexiques),
                    dict_dir=dict_dir if os.path.isdir(dict_dir) else "",
                ),
                num_threads=2, debug=False, provider="cpu"),
            max_num_sentences=1)
        tts = sherpa_onnx.OfflineTts(cfg)
        rapport["synthese"] = {}
        os.makedirs(os.environ["WAV_DIR"], exist_ok=True)
        for sid in LOCUTEURS:
            audio = tts.generate(PHRASE, sid=sid, speed=1.0)
            x = np.array(audio.samples, dtype=np.float32)
            sr = int(audio.sample_rate)
            if x.size == 0 or not np.all(np.isfinite(x)):
                rapport["erreurs"].append(f"sid {sid} : audio vide ou non fini")
                continue
            duree = x.size / sr
            crete = float(np.max(np.abs(x)))
            rms = float(np.sqrt(np.mean(x.astype(np.float64) ** 2)))
            tons = tonalites(x, sr)
            rapport["synthese"][str(sid)] = {"duree_s": round(duree, 2), "sr": sr, "crete": round(crete, 4),
                                             "rms": round(rms, 4), "tonalites_db": tons}
            if duree < 2.0 or crete < 0.05 or rms < 0.01:
                rapport["erreurs"].append(f"sid {sid} : audio trop faible ou trop court")
            if tons is None:
                rapport["erreurs"].append(f"sid {sid} : aucune trame voisée")
            else:
                for f in ("4800", "9600"):
                    if tons[f] > SEUIL_TONALITE_DB:
                        rapport["erreurs"].append(f"sid {sid} : tonalité {f} Hz à {tons[f]} dB")
            pcm = np.clip(x, -1, 1)
            with wave.open(os.path.join(os.environ["WAV_DIR"], f"kokoro-sid{sid}.wav"), "wb") as w:
                w.setnchannels(1)
                w.setsampwidth(2)
                w.setframerate(sr)
                w.writeframes((pcm * 32767).astype("<i2").tobytes())
    except Exception as e:  # la synthèse est un contrôle : son échec est une erreur
        rapport["erreurs"].append(f"synthèse : {type(e).__name__} : {e}")

    with open(os.environ["RAPPORT"], "w", encoding="utf-8") as f:
        json.dump(rapport, f, ensure_ascii=False, indent=2)
    annoter("notice", "archive " + json.dumps(rapport.get("archive")) + " ; modèle " + json.dumps(rapport.get("modele")))
    annoter("notice", "licence " + json.dumps(rapport.get("licence")) + " ; membres " + str(rapport.get("membres")))
    annoter("notice", "fichiers " + json.dumps({k: v["octets"] for k, v in rapport["fichiers"].items()}))
    if "synthese" in rapport:
        annoter("notice", "synthèse " + json.dumps(rapport["synthese"], ensure_ascii=False))
    for erreur in rapport["erreurs"]:
        annoter("error", erreur)
    if not rapport["erreurs"]:
        annoter("notice", "Contrôles conformes : archive, fichiers annexes, licence, taille du modèle et synthèse.")
    return 1 if rapport["erreurs"] else 0


if __name__ == "__main__":
    try:
        sys.exit(main())
    except Exception as e:
        annoter("error", f"script : {type(e).__name__} : {e}")
        sys.exit(1)

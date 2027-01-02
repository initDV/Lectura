#!/usr/bin/env python3
"""Empreinte de l'Atlas installé, règle de la référence v0.7.5 (CI).

Règle partagée (Android : AtlasEmpreinte.java ; PC : linux/src/atlas_fingerprint.cpp) :
- chaque JSON d'un ZIP est nommé « slug/nom » (slug du pack, pas le domain_id) ;
- le fichier « packs-index.json » de l'index installé est ajouté à plat ;
- tous les chemins triés ensemble ; SHA-256 de nom + NUL + octets + NUL ;
- vide si : pas d'index, ZIP ambigu, ZIP illisible, entrée > 16 Mio, chemin en double.

Ce script reproduit la règle PC en Python, faute de Qt pour compiler le PC en CI ; il sert de contrôle
croisé sur les vrais ZIP, à côté du contrôle Java.

Usage : empreinte_atlas.py <racine holo-atlas> <fichier slugs> <packs-index.json> <attendu>
Code de sortie 1 si l'empreinte diffère de l'attendu.
"""
import hashlib
import os
import sys
import zipfile

NOM_INDEX = "packs-index.json"
LIMITE_ENTREE = 16 * 1024 * 1024


def empreinte(racine, slugs, index_octets):
    if not index_octets:
        return ""
    fichiers = []
    for slug in sorted(set(slugs)):
        dossier = os.path.join(racine, slug)
        zips = sorted(n for n in os.listdir(dossier) if n.endswith(".zip")) if os.path.isdir(dossier) else []
        if not zips:
            continue
        if len(zips) > 1:
            return ""
        try:
            with zipfile.ZipFile(os.path.join(dossier, zips[0])) as archive:
                paquet = []
                for info in archive.infolist():
                    nom = info.filename
                    if nom.endswith("/") or not nom.endswith(".json"):
                        continue
                    if info.file_size > LIMITE_ENTREE:
                        return ""
                    paquet.append((f"{slug}/{nom}", archive.read(nom)))
        except (zipfile.BadZipFile, OSError):
            return ""
        if not paquet:  # ZIP sans JSON : pas d'empreinte (comme PC et Android)
            return ""
        fichiers.extend(paquet)
    fichiers.append((NOM_INDEX, index_octets))
    chemins = [c for c, _ in fichiers]
    if len(set(chemins)) != len(chemins):
        return ""
    h = hashlib.sha256()
    for chemin, octets in sorted(fichiers, key=lambda f: f[0]):
        h.update(chemin.encode("utf-8") + b"\0" + octets + b"\0")
    return h.hexdigest()


def main():
    racine, slugs_path, index_path, attendu = sys.argv[1:5]
    with open(slugs_path, encoding="utf-8") as f:
        slugs = [ligne.split()[0] for ligne in f if ligne.strip()]
    with open(index_path, "rb") as f:
        index_octets = f.read()
    obtenu = empreinte(racine, slugs, index_octets)
    print(f"python slug/nom + index : {obtenu or '(vide)'}")
    print(f"attendu                 : {attendu}")
    if obtenu != attendu:
        print("DIFFÈRE")
        sys.exit(1)
    print("CONCORDE")


if __name__ == "__main__":
    main()

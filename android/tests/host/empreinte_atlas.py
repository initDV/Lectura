#!/usr/bin/env python3
"""Diagnostic de l'empreinte Atlas v0.7.5 : variantes calculées à partir des vrais ZIP (CI).

Ne change aucune règle : chaque variante est calculée à côté, et comparée à l'empreinte attendue.
Règle Linux (linux/src/atlas_fingerprint.cpp) : nom = préfixe + '/' + nom du JSON dans le ZIP ;
tous les chemins triés ensemble ; SHA-256 de nom + NUL + octets + NUL. Ce script reproduit la règle
en Python, faute de Qt pour compiler le PC en CI.

Usage : empreinte_atlas.py <racine holo-atlas> <correspondance slug domain_id> <packs-index.json> <attendu>
"""
import hashlib
import os
import sys
import zipfile


def lit_zips(racine, correspondance):
    """Renvoie [(slug, domain_id, [(nom_dans_zip, octets)])] ; une seule archive par dossier."""
    sortie = []
    for slug, domain_id in correspondance:
        dossier = os.path.join(racine, slug)
        zips = sorted(n for n in os.listdir(dossier) if n.endswith(".zip")) if os.path.isdir(dossier) else []
        if len(zips) != 1:
            raise SystemExit(f"{slug} : {len(zips)} ZIP (attendu 1)")
        with zipfile.ZipFile(os.path.join(dossier, zips[0])) as archive:
            jsons = []
            for info in archive.infolist():
                nom = info.filename
                if nom.endswith("/") or not nom.endswith(".json"):
                    continue
                if info.file_size > 16 * 1024 * 1024:
                    raise SystemExit(f"{slug} : entrée > 16 Mio : {nom}")
                jsons.append((nom, archive.read(nom)))
        sortie.append((slug, domain_id, jsons))
    return sortie


def empreinte(fichiers):
    """fichiers : liste de (chemin, octets). Tri global, doublon refusé (vide)."""
    if not fichiers:
        return ""
    fichiers = sorted(fichiers, key=lambda f: f[0])
    chemins = [c for c, _ in fichiers]
    if len(set(chemins)) != len(chemins):
        return ""
    h = hashlib.sha256()
    for chemin, octets in fichiers:
        h.update(chemin.encode("utf-8") + b"\0" + octets + b"\0")
    return h.hexdigest()


def main():
    racine, corr_path, index_path, attendu = sys.argv[1:5]
    correspondance = []
    with open(corr_path, encoding="utf-8") as f:
        for ligne in f:
            c = ligne.split()
            if len(c) == 2:
                correspondance.append((c[0], c[1]))
    paquets = lit_zips(racine, correspondance)
    total = sum(len(j) for _, _, j in paquets)
    print(f"domaines={len(paquets)} json_total={total}")
    for slug, domain_id, jsons in paquets:
        print(f"  {slug} ({domain_id}) : {len(jsons)} JSON ; premier={jsons[0][0] if jsons else '-'}")
    with open(index_path, "rb") as f:
        index_octets = f.read()

    def ensemble(prefixe):
        return [(f"{prefixe(slug, domain_id)}/{nom}", octets) for slug, domain_id, jsons in paquets
                for nom, octets in jsons]

    variantes = {
        "V1 domain_id/nom (règle Linux)": ensemble(lambda s, d: d),
        "V2 slug/nom": ensemble(lambda s, d: s),
        "V3 domain_id/nom + packs-index.json": ensemble(lambda s, d: d) + [("packs-index.json", index_octets)],
        "V4 slug/nom + packs-index.json": ensemble(lambda s, d: s) + [("packs-index.json", index_octets)],
        "V5 nom sans préfixe (Cerveau, à plat)": [(nom, octets) for _, _, jsons in paquets for nom, octets in jsons],
    }
    for nom, fichiers in variantes.items():
        h = empreinte(fichiers)
        marque = "CONCORDE" if h == attendu else "diffère"
        print(f"{marque:9} {nom} : {h or '(vide)'}")
    print(f"attendu   : {attendu}")


if __name__ == "__main__":
    main()

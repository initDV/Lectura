#!/usr/bin/env python3
"""Passages des 650 fiches Atlas (10 domaines), composés comme dans ProcesseurPaquet.passage (Java).

Source : atlas-index-650-v1.zip, commit 904684c du dépôt Cerveau-de-lectura (paquet Atlas 7916078).
Usage : passages_processeur.py paquet.zip sortie.json
Vérifie l’empreinte du ZIP, du corpus Atlas, des domaines et de chaque image, puis écrit [{id, text}].
Ce script est indépendant du code Java : le contrôle hôte compare les deux.
"""
import hashlib
import json
import sys
import zipfile

ZIP_SHA256 = "d8708d668ff17ad17d76a59d6ea02725538874f53073e48153e8db83c1924206"
ATLAS_SHA256 = "46350dec1b3bc283770d9c16c72d0852c07527ada32ff4efab0fb141fdc63526"
SOURCE_COMMIT = "7916078cd269935f45ae24f01568a7aee1b48257"
SCHEMA = "lectura-atlas-index-v1"
CARTES = 650


def sha(data: bytes) -> str:
    return hashlib.sha256(data).hexdigest()


def passage(c: dict) -> str:
    texte = f"Titre: {c['title_fr']}\nDescription: {c['description_fr']}\nQuand utiliser: {c['when_to_use']}"
    if c.get("triggers"):
        texte += "\nDéclencheurs: " + " ".join(c["triggers"])
    if c.get("search_terms"):
        texte += "\nRecherche: " + " ".join(c["search_terms"])
    if c.get("pitfalls"):
        texte += "\nPrécautions: " + " ".join(c["pitfalls"])
    return texte


def main() -> None:
    zip_path, out = sys.argv[1], sys.argv[2]
    with open(zip_path, "rb") as f:
        raw_zip = f.read()
    if sha(raw_zip) != ZIP_SHA256:
        raise SystemExit("ZIP : empreinte inattendue")
    z = zipfile.ZipFile(zip_path)
    racine = json.loads(z.read("atlas/index.json").decode("utf-8"))
    if racine["schema"] != SCHEMA or racine["source"]["commit"] != SOURCE_COMMIT:
        raise SystemExit("schéma ou source inattendus")
    if racine["content_sha256"] != ATLAS_SHA256:
        raise SystemExit("empreinte du corpus Atlas inattendue")
    cartes = racine["cards"]
    if racine["count"] != CARTES or len(cartes) != CARTES or len({c["id"] for c in cartes}) != CARTES:
        raise SystemExit("nombre de fiches ou identifiants inattendus")
    domaines = {d["domain_id"]: d["count"] for d in racine["domains"]}
    if sum(domaines.values()) != CARTES or len(domaines) != 10:
        raise SystemExit("domaines inattendus")
    for dom, n in domaines.items():
        if sum(1 for c in cartes if c["domain_id"] == dom) != n:
            raise SystemExit("compte par domaine inattendu : " + dom)
    sortie = []
    for c in cartes:
        image = z.read("atlas/" + c["image"])
        if sha(image) != c["image_sha256"]:
            raise SystemExit("image inattendue : " + c["id"])
        sortie.append({"id": c["id"], "text": passage(c)})
    with open(out, "w", encoding="utf-8") as f:
        json.dump(sortie, f, ensure_ascii=False, indent=1)
        f.write("\n")
    print(f"passages écrits : {len(sortie)}")


if __name__ == "__main__":
    main()

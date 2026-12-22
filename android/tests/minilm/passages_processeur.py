#!/usr/bin/env python3
"""Passages des 100 fiches Processeur, composés comme ProcessorAtlasIndexLoader.kt (commit 2f34172).

Usage : passages_processeur.py paquet.zip sortie.json
Vérifie l’empreinte du ZIP, du corpus Atlas et de chaque image, puis écrit [{id, text}].
Ce script est indépendant du code Java : le contrôle hôte compare les deux.
"""
import hashlib
import json
import sys
import zipfile

ZIP_SHA256 = "4bbaf8a0dc959e17d7f374d1e4acf350e7bc39fc9c0845f57e1cfa237576491f"
ATLAS_SHA256 = "1b596971797c18a42cf3f40fdbe7c7aa2b183c56b6c332d685fb2f28f8abfe27"
SOURCE_COMMIT = "657c75136f4415d654934968552e0cf03b4e551f"
CARTES = 100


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
    index_bytes = z.read("processor/index.json")
    racine = json.loads(index_bytes.decode("utf-8"))
    if racine["schema"] != "lectura-processor-index-v1" or racine["source"]["commit"] != SOURCE_COMMIT:
        raise SystemExit("schéma ou source inattendus")
    if racine["content_sha256"] != ATLAS_SHA256:
        raise SystemExit("empreinte du corpus Atlas inattendue")
    cartes = racine["cards"]
    if racine["count"] != CARTES or len(cartes) != CARTES or len({c["id"] for c in cartes}) != CARTES:
        raise SystemExit("nombre de fiches ou identifiants inattendus")
    sortie = []
    for c in cartes:
        image = z.read("processor/" + c["image"])
        if sha(image) != c["image_sha256"]:
            raise SystemExit("image inattendue : " + c["id"])
        sortie.append({"id": c["id"], "text": passage(c)})
    with open(out, "w", encoding="utf-8") as f:
        json.dump(sortie, f, ensure_ascii=False, indent=1)
        f.write("\n")
    print(f"passages écrits : {len(sortie)}")


if __name__ == "__main__":
    main()

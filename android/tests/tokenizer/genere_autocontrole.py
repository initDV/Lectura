"""Génère TokenizerAutocontroleData.java depuis la référence produite par la bibliothèque tokenizers.

Usage : genere_autocontrole.py references-publiques.jsonl references-cas.jsonl > TokenizerAutocontroleData.java

Échantillon : les 36 encodages des cas difficiles + les 40 premiers encodages des phrases publiques.
Les textes sont les entrées préfixées (« query: » / « passage: »). Les IDs viennent de tokenizers, jamais du Java.
Les IDs sont écrits en chaînes (« 0,6,…») pour rester sous la limite de taille de méthode Java.
Ce fichier n’est jamais committé : la CI le génère dans un dossier temporaire et l’exécute contre le tokenizer téléchargé.
"""
import json
import sys


def read(path):
    header, encodings = None, []
    for number, line in enumerate(open(path, encoding="utf-8"), 1):
        if not line.strip():
            continue
        record = json.loads(line)
        kind = record.get("record_type")
        if kind == "header":
            if header is not None:
                raise SystemExit(f"{path}:{number} : second en-tête")
            header = record
        elif kind == "encoding":
            encodings.append(record)
        else:
            raise SystemExit(f"{path}:{number} : record_type inconnu {kind!r}")
    if header is None:
        raise SystemExit(f"{path} : en-tête absent")
    if header.get("format") != "cerveau-token-reference-v1":
        raise SystemExit(f"{path} : format inattendu {header.get('format')!r}")
    return header, encodings


def java(value):
    return json.dumps(value, ensure_ascii=True)


def main():
    public_header, public = read(sys.argv[1])
    _, cas = read(sys.argv[2])
    selected = cas + public[:40]
    if not selected:
        raise SystemExit("échantillon vide")
    lines = [
        "package io.github.initdv.lectura;",
        "",
        "/** GÉNÉRÉ en CI par android/tests/tokenizer/genere_autocontrole.py. Ne pas éditer. */",
        "final class TokenizerAutocontroleData {",
        "    private TokenizerAutocontroleData() {}",
        "",
        f"    static final String SOURCE = {java('tokenizer_sha256=' + public_header['tokenizer_sha256'] + ' encodages=' + str(len(selected)))};",
        "    static final String[] TEXTS = {",
    ]
    lines += [f"        {java(r['prefix'] + r['text'])}," for r in selected]
    lines += ["    };", "    static final String[] IDS = {"]
    lines += ["        " + java(",".join(str(int(i)) for i in r["ids"])) + "," for r in selected]
    lines += ["    };", "}", ""]
    sys.stdout.write("\n".join(lines))


if __name__ == "__main__":
    main()

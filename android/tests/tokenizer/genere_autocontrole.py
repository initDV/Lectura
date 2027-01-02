"""Génère TokenizerAutocontroleData.java depuis la référence produite par la bibliothèque tokenizers.

Usage : genere_autocontrole.py references-publiques.jsonl references-cas.jsonl [--json echantillon.json] > TokenizerAutocontroleData.java

--json écrit l’échantillon en JSON (octets déterministes) : c’est le fichier publié dans la Release brouillon.
Son SHA-256 est écrit dans le Java (SAMPLE_SHA256) ; l’application le compare à l’empreinte épinglée (Cerveau.java).

Échantillon : les 36 encodages des cas difficiles + les 40 premiers encodages des phrases publiques.
Les textes sont les entrées préfixées (« query: » / « passage: »). Les IDs viennent de tokenizers, jamais du Java.
Les IDs sont écrits en chaînes (« 0,6,…») pour rester sous la limite de taille de méthode Java.
Ce fichier n’est jamais committé : la CI le génère dans un dossier temporaire et l’exécute contre le tokenizer téléchargé.
"""
import hashlib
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


def echantillon_json(header, selected):
    """Échantillon publié : textes préfixés (phrases publiques et cas difficiles) et IDs de la référence."""
    doc = {
        "format": "cerveau-autocontrole-tokenizer-v1",
        "tokenizer_sha256": header["tokenizer_sha256"],
        "encodages": [
            {"id": r.get("id"), "texte": r["prefix"] + r["text"], "ids": [int(i) for i in r["ids"]]}
            for r in selected
        ],
    }
    return (json.dumps(doc, ensure_ascii=True, indent=1, sort_keys=True) + "\n").encode("ascii")


def main():
    args = sys.argv[1:]
    json_sortie = None
    if "--json" in args:
        i = args.index("--json")
        if i + 1 >= len(args):
            raise SystemExit("--json : chemin attendu")
        json_sortie = args[i + 1]
        del args[i:i + 2]
    if len(args) != 2:
        raise SystemExit("usage : genere_autocontrole.py publiques.jsonl cas.jsonl [--json sortie.json]")
    public_header, public = read(args[0])
    _, cas = read(args[1])
    selected = cas + public[:40]
    if not selected:
        raise SystemExit("échantillon vide")
    corps = echantillon_json(public_header, selected)
    sha = hashlib.sha256(corps).hexdigest()
    if json_sortie:
        with open(json_sortie, "wb") as f:
            f.write(corps)
    lines = [
        "package io.github.initdv.lectura;",
        "",
        "/** GÉNÉRÉ en CI par android/tests/tokenizer/genere_autocontrole.py. Ne pas éditer. */",
        "final class TokenizerAutocontroleData {",
        "    private TokenizerAutocontroleData() {}",
        "",
        f"    static final String SOURCE = {java('tokenizer_sha256=' + public_header['tokenizer_sha256'] + ' encodages=' + str(len(selected)))};",
        f"    /** SHA-256 de l’échantillon JSON publié dans la Release brouillon. */",
        f"    static final String SAMPLE_SHA256 = {java(sha)};",
        "    static final String[] TEXTS = {",
    ]
    lines += [f"        {java(r['prefix'] + r['text'])}," for r in selected]
    lines += ["    };", "    static final String[] IDS = {"]
    lines += ["        " + java(",".join(str(int(i)) for i in r["ids"])) + "," for r in selected]
    lines += ["    };", "}", ""]
    sys.stdout.write("\n".join(lines))


if __name__ == "__main__":
    main()

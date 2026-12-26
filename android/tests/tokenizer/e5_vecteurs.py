"""Vecteurs de référence PC : même code que cerveau/e5_onnx.py (E5OnnxEncoder), CPU, pour les mêmes phrases.

Usage : PYTHONPATH=cerveau/src e5_vecteurs.py MODELE TOKENIZER SORTIE PHRASES.jsonl [PHRASES2.jsonl ...]
Sortie : JSON, une entrée par (texte, rôle) : {id, role, text, vector}.
"""
import json
import sys

from cerveau.e5_onnx import MODEL_SHA256, E5OnnxEncoder


def main():
    model, tokenizer, out = sys.argv[1], sys.argv[2], sys.argv[3]
    encoder = E5OnnxEncoder(model, tokenizer, expected_model_sha256=MODEL_SHA256)
    records = []
    for path in sys.argv[4:]:
        for line in open(path, encoding="utf-8"):
            if not line.strip():
                continue
            item = json.loads(line)
            for role in ("query", "passage"):
                vector = encoder.embed(item["text"], role=role)
                records.append({"id": item["id"], "role": role, "text": item["text"], "vector": vector})
    with open(out, "w", encoding="utf-8") as stream:
        json.dump({"model_sha256": encoder.model_sha256, "records": records}, stream, ensure_ascii=False)
    print(f"{len(records)} vecteurs écrits ; modèle {encoder.model_sha256}")


if __name__ == "__main__":
    main()

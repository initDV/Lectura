#!/usr/bin/env python3
"""Référence Python du moteur MiniLM (même sémantique que OnnxMiniLmTextEmbedder, Cerveau 2f34172).

Usage : reference_minilm.py modele.onnx tokenizer.json phrases.json sortie.json
- ids : tokenizers (encode avec les jetons spéciaux, puis au plus 256 jetons), comme DJL dans l’embedder Kotlin ;
- vecteur : ONNX Runtime, moyenne masquée, normalisation L2, dimension 384.
Les phrases sont des textes d’essai fictifs ; aucune phrase d’utilisateur.
"""
import hashlib
import json
import sys

import numpy as np
import onnxruntime as ort
from tokenizers import Tokenizer

MAX_TOKENS = 256


def main():
    model, tok_path, phrases_path, out = sys.argv[1:5]
    tok = Tokenizer.from_file(tok_path)
    if "--config" in sys.argv:
        cfg = json.loads(tok.to_str())
        for key in ("normalizer", "pre_tokenizer", "post_processor", "truncation", "padding", "decoder"):
            print(f"CONFIG {key} = {json.dumps(cfg.get(key), ensure_ascii=False)[:1500]}")
        print(f"CONFIG model.type = {cfg['model']['type']} vocab={len(cfg['model']['vocab'])}")
    sess = ort.InferenceSession(model, providers=["CPUExecutionProvider"])
    names = {i.name for i in sess.get_inputs()}
    with open(phrases_path, encoding="utf-8") as f:
        phrases = json.load(f)
    records = []
    for p in phrases:
        text = p["text"] * int(p.get("repeat", 1))
        enc = tok.encode(text)
        ids = list(enc.ids[:MAX_TOKENS])
        mask = list(enc.attention_mask[:MAX_TOKENS])
        feed = {
            "input_ids": np.array([ids], dtype=np.int64),
            "attention_mask": np.array([mask], dtype=np.int64),
        }
        if "token_type_ids" in names:
            feed["token_type_ids"] = np.zeros((1, len(ids)), dtype=np.int64)
        hidden = np.asarray(sess.run(None, feed)[0], dtype=np.float64)
        if hidden.ndim == 3:
            m = np.array(mask, dtype=np.float64)[None, :, None]
            vec = (hidden * m).sum(axis=1) / m.sum(axis=1)
        else:
            vec = hidden.reshape(1, -1)
        vec = vec[0] / np.linalg.norm(vec[0])
        norm = tok.normalizer.normalize_str(text) if tok.normalizer is not None else text
        pre = [w for w, _ in tok.pre_tokenizer.pre_tokenize_str(norm)] if tok.pre_tokenizer is not None else [norm]
        records.append({"id": p["id"], "text": text, "ids": ids, "vector": vec.tolist(),
                        "tokens": list(enc.tokens[:MAX_TOKENS]), "normalized": norm, "pre": pre})
    def sha(path):
        with open(path, "rb") as fh:
            return hashlib.sha256(fh.read()).hexdigest()

    with open(out, "w", encoding="utf-8") as f:
        json.dump({"model_sha256": sha(model), "tokenizer_sha256": sha(tok_path), "records": records},
                  f, ensure_ascii=False)
    print(f"référence écrite : {len(records)} phrases, ORT {ort.__version__}")


if __name__ == "__main__":
    main()

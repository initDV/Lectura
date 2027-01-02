"""Top-3 de référence PC pour la comparaison téléphone / PC (CI uniquement).

Même code que cerveau/e5_onnx.py (E5OnnxEncoder) et cerveau/atlas_index.py (load_or_rebuild_index) :
mêmes poids, même tokenizer, même index des fiches. En plus, des variantes d’exécution ONNX (threads, niveau
d’optimisation) pour mesurer le bruit numérique à l’intérieur du PC.

Usage : PYTHONPATH=cerveau/src top3_pc.py MODELE TOKENIZER ATLAS_DIR INDEX PHRASES.jsonl SORTIE.json

Sortie : {model_sha256, tokenizer_sha256, index_sha256, phrases: [...], variantes: {...}}
Chaque phrase : id, text, query (vecteur float32 converti), pc_top3 [{id, title, score}], pc_gap, pc_near.
"""
import hashlib
import json
import sys

import numpy as np
import onnxruntime as ort

from cerveau.atlas_index import load_or_rebuild_index
from cerveau.e5_onnx import E5OnnxEncoder


def sha256_file(path):
    h = hashlib.sha256()
    with open(path, "rb") as stream:
        for block in iter(lambda: stream.read(1 << 20), b""):
            h.update(block)
    return h.hexdigest()


def session(model, threads, level):
    options = ort.SessionOptions()
    options.intra_op_num_threads = threads
    options.inter_op_num_threads = 1
    options.execution_mode = ort.ExecutionMode.ORT_SEQUENTIAL
    options.graph_optimization_level = level
    return ort.InferenceSession(model, sess_options=options, providers=["CPUExecutionProvider"])


def session_telephone(model):
    """Configuration de OrtLocal côté téléphone (E5Encoder, THREADS = 4) : prépacking désactivé, arène mémoire
    désactivée, niveau d’optimisation par défaut (ENABLE_ALL, comme l’APK qui ne le fixe pas)."""
    options = ort.SessionOptions()
    options.intra_op_num_threads = 4
    options.inter_op_num_threads = 1
    options.execution_mode = ort.ExecutionMode.ORT_SEQUENTIAL
    options.enable_cpu_mem_arena = False
    options.add_session_config_entry("session.disable_prepacking", "1")
    return ort.InferenceSession(model, sess_options=options, providers=["CPUExecutionProvider"])


def embed_with(sess, encoder, text, role):
    """Copie de E5OnnxEncoder.embed, avec une autre session ONNX. Même tokenizer, même pooling, même normalisation."""
    encoded = encoder._tokenizer.encode(f"{role}: {text}")
    feed = {
        "input_ids": np.asarray([encoded.ids], dtype=np.int64),
        "attention_mask": np.asarray([encoded.attention_mask], dtype=np.int64),
    }
    if "token_type_ids" in encoder._inputs:
        feed["token_type_ids"] = np.asarray([encoded.type_ids], dtype=np.int64)
    raw = np.asarray(sess.run([encoder._output_name], feed)[0], dtype=np.float32)
    if raw.ndim == 3:
        mask = feed["attention_mask"].astype(np.float32)[..., None]
        vector = (raw * mask).sum(axis=1) / np.maximum(mask.sum(axis=1), 1e-9)
    else:
        vector = raw
    vector = vector.reshape(-1).astype(np.float32)
    return (vector / float(np.linalg.norm(vector))).astype(np.float32)


def top3_dot(query, cards):
    """Même calcul que load_or_rebuild_index : produit scalaire, tri décroissant stable."""
    scored = []
    for card in cards:
        score = sum(a * b for a, b in zip(query.tolist(), card["vector"], strict=True))
        scored.append((card["id"], card["title"], score))
    scored.sort(key=lambda row: row[2], reverse=True)
    top1 = scored[0][2]
    near = sum(top1 - row[2] < 0.01 for row in scored)
    gap = top1 - scored[1][2] if len(scored) > 1 else None
    return [{"id": i, "title": t, "score": s} for i, t, s in scored[:3]], gap, near


def main():
    model, tokenizer, atlas, index, phrases_path, out_path = sys.argv[1:7]
    encoder = E5OnnxEncoder(model, tokenizer)
    result = load_or_rebuild_index(atlas, index, encoder=encoder, query=None)
    if result.status.value not in ("ready", "rebuilt"):
        raise SystemExit(f"index : {result.status.value} : {result.reason}")
    cards = json.load(open(index, encoding="utf-8"))["cards"]
    phrases = [json.loads(line) for line in open(phrases_path, encoding="utf-8") if line.strip()]

    queries = []
    for item in phrases:
        query_vec = np.asarray(encoder.embed(item["text"], role="query"), dtype=np.float32)
        top, gap, near = top3_dot(query_vec, cards)
        queries.append({
            "id": item["id"], "text": item["text"],
            "query": query_vec.tolist(), "pc_top3": top,
            "pc_gap": gap, "pc_near": near,
        })

    # Variantes d’exécution : mêmes poids, autre parallélisme ou optimisation. Le contrôle vérifie d’abord que la
    # session de référence de ce script reproduit exactement encoder.embed (sinon la comparaison n’a pas de sens).
    base = session(model, 2, ort.GraphOptimizationLevel.ORT_ENABLE_ALL)
    check = embed_with(base, encoder, phrases[0]["text"], "query")
    reference = np.asarray(queries[0]["query"], dtype=np.float32)
    ecart_controle = float(np.max(np.abs(check - reference)))
    if ecart_controle > 1e-6:
        raise SystemExit(f"contrôle : session de référence différente de E5OnnxEncoder (écart {ecart_controle})")

    variantes = {
        "threads1": session(model, 1, ort.GraphOptimizationLevel.ORT_ENABLE_ALL),
        "threads4": session(model, 4, ort.GraphOptimizationLevel.ORT_ENABLE_ALL),
        "opt-basic": session(model, 2, ort.GraphOptimizationLevel.ORT_ENABLE_BASIC),
        "opt-off": session(model, 2, ort.GraphOptimizationLevel.ORT_DISABLE_ALL),
        "config-telephone": session_telephone(model),
    }
    rapport_variantes = {}
    for nom, sess in variantes.items():
        lignes = []
        for q in queries:
            vec = embed_with(sess, encoder, q["text"], "query")
            ref = np.asarray(q["query"], dtype=np.float32)
            top, _, _ = top3_dot(vec, cards)
            lignes.append({
                "id": q["id"],
                "cos": float(np.dot(vec, ref)),
                "ecart_max_composante": float(np.max(np.abs(vec - ref))),
                "top3": [t["id"] for t in top],
                "top3_scores": [t["score"] for t in top],
            })
        rapport_variantes[nom] = lignes

    out = {
        "model_sha256": encoder.model_sha256,
        "tokenizer_sha256": encoder.tokenizer_sha256,
        "index_sha256": sha256_file(index),
        "controle_session": ecart_controle,
        "phrases": queries,
        "variantes": rapport_variantes,
    }
    with open(out_path, "w", encoding="utf-8") as stream:
        json.dump(out, stream, ensure_ascii=False)
    print(f"{len(queries)} phrases ; contrôle de session : écart {ecart_controle:.2e} ; variantes : {', '.join(variantes)}")


if __name__ == "__main__":
    main()

"""Rapport de comparaison top-3 (CI) : PC (top3_pc.py) contre code Android (ComparaisonTop3Check), et bruit numérique PC.

Usage : comparaison_rapport.py pc.json java.json rapport.md rapport.json

Ce rapport ne mesure PAS le téléphone : l’encodage Android (tokenizer Java, ONNX Runtime Android) n’est pas exécuté ici.
Il dit si le classement Android est identique au classement PC sur les mêmes vecteurs, et de combien les scores
peuvent bouger quand l’exécution ONNX change (threads, optimisation). C’est une borne basse de l’écart téléphone/PC.
"""
import json
import sys


def ordered(a, b):
    return a == b


def main():
    pc_path, java_path, md_path, json_path = sys.argv[1:5]
    pc = json.load(open(pc_path, encoding="utf-8"))
    java = {row["id"]: row for row in json.load(open(java_path, encoding="utf-8"))}
    phrases = pc["phrases"]

    top1_diff = top3_ordre_diff = top3_ensemble_diff = 0
    ecart_score = 0.0
    ecart_gap = 0.0
    ecart_near = 0
    lignes = []
    for p in phrases:
        j = java[p["id"]]
        pc_ids = [t["id"] for t in p["pc_top3"]]
        j_ids = [t["id"] for t in j["top3"]]
        if pc_ids[0] != j_ids[0]:
            top1_diff += 1
        if not ordered(pc_ids, j_ids):
            top3_ordre_diff += 1
        if set(pc_ids) != set(j_ids):
            top3_ensemble_diff += 1
        for a, b in zip(p["pc_top3"], j["top3"]):
            ecart_score = max(ecart_score, abs(a["score"] - b["score"]))
        if p["pc_gap"] is not None and j["gap"] is not None:
            ecart_gap = max(ecart_gap, abs(p["pc_gap"] - j["gap"]))
        ecart_near = max(ecart_near, abs(p["pc_near"] - j["near"]))
        lignes.append((p["id"], pc_ids, j_ids, p["pc_top3"][0]["score"], p["pc_gap"], p["pc_near"]))

    variantes = {}
    for nom, rows in pc["variantes"].items():
        cos = [r["cos"] for r in rows]
        comp = [r["ecart_max_composante"] for r in rows]
        diff_ordre = diff_ens = 0
        ecart_top1 = 0.0
        for p, r in zip(phrases, rows):
            ref_ids = [t["id"] for t in p["pc_top3"]]
            if r["top3"] != ref_ids:
                diff_ordre += 1
            if set(r["top3"]) != set(ref_ids):
                diff_ens += 1
            ecart_top1 = max(ecart_top1, abs(r["top3_scores"][0] - p["pc_top3"][0]["score"]))
        variantes[nom] = {
            "cos_min": min(cos),
            "ecart_composante_max": max(comp),
            "top3_ordre_different": diff_ordre,
            "top3_ensemble_different": diff_ens,
            "ecart_score_top1_max": ecart_top1,
        }

    resume = {
        "phrases": len(phrases),
        "modele_sha256": pc["model_sha256"],
        "index_sha256": pc["index_sha256"],
        "controle_session_pc": pc["controle_session"],
        "android_contre_pc": {
            "top1_different": top1_diff,
            "top3_ordre_different": top3_ordre_diff,
            "top3_ensemble_different": top3_ensemble_diff,
            "ecart_score_max": ecart_score,
            "ecart_gap_max": ecart_gap,
            "ecart_near_max": ecart_near,
        },
        "variantes_pc": variantes,
    }
    with open(json_path, "w", encoding="utf-8") as stream:
        json.dump(resume, stream, ensure_ascii=False, indent=2)

    md = []
    md.append("# Comparaison top-3 (CI) : code Android contre PC\n")
    md.append(f"Phrases : {len(phrases)} · modèle `{pc['model_sha256'][:8]}…` · index `{pc['index_sha256'][:8]}…`\n")
    a = resume["android_contre_pc"]
    md.append("## Code Android contre PC (mêmes vecteurs)\n")
    md.append(f"- top-1 différent : {a['top1_different']} / {len(phrases)}")
    md.append(f"- top-3 dans un autre ordre : {a['top3_ordre_different']}")
    md.append(f"- top-3 avec d’autres fiches : {a['top3_ensemble_different']}")
    md.append(f"- écart de score max (top-3) : {a['ecart_score_max']:.3e}")
    md.append(f"- écart top1-top2 max : {a['ecart_gap_max']:.3e} · écart « proches du top1 » max : {a['ecart_near_max']}\n")
    md.append("## Bruit numérique PC (variantes ONNX contre la session de référence)\n")
    md.append("| variante | cos min | écart composante max | top-3 ordre différent | top-3 ensemble différent | écart score top1 max |")
    md.append("|---|---|---|---|---|---|")
    for nom, v in variantes.items():
        md.append(f"| {nom} | {v['cos_min']:.8f} | {v['ecart_composante_max']:.3e} | {v['top3_ordre_different']} | "
                  f"{v['top3_ensemble_different']} | {v['ecart_score_top1_max']:.3e} |")
    md.append("\n## Détail par phrase\n")
    md.append("| id | PC top-3 | Android top-3 | score top1 | gap | proches |")
    md.append("|---|---|---|---|---|---|")
    for pid, pc_ids, j_ids, s1, gap, near in lignes:
        g = "—" if gap is None else f"{gap:.4f}"
        md.append(f"| {pid} | {' > '.join(pc_ids)} | {' > '.join(j_ids)} | {s1:.4f} | {g} | {near} |")
    open(md_path, "w", encoding="utf-8").write("\n".join(md) + "\n")
    print("\n".join(md[:12]))


if __name__ == "__main__":
    main()

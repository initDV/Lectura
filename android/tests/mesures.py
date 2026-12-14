#!/usr/bin/env python3
"""Met en forme les mesures de l’émulateur (job « mesures » du workflow Android).

Entrée : le dossier des journaux bruts (android-holo-cout.txt, android-holo-export.txt, android-holo-securite.txt,
android-surface-directe.txt), tels que `am instrument` les écrit. Sortie : un dossier versionné, lisible par l’API :
  holo-cout.csv          une ligne par hologramme (100), classée du plus lourd au plus léger
  holo-cout-resume.md    dix plus lourds, ce qu’ils ont en commun, CPU-020 et CPU-062, écarts entre passages
  resultats-*.txt        lignes LECTURA_OK / LECTURA_ERROR des autres phases (sans le reste du journal)

Usage : python3 android/tests/mesures.py <dossier-bruts> <dossier-sortie> <sha-du-commit>
"""
import csv
import os
import re
import statistics
import sys

MARK = re.compile(r"LECTURA_CSV (.*)$")
RESULT = re.compile(r"(LECTURA_(?:OK|ERROR|COMPLETE).*)$")
PHASES = {
    "android-holo-export.txt": "resultats-holo-export.txt",
    "android-holo-securite.txt": "resultats-holo-securite.txt",
    "android-surface-directe.txt": "resultats-surface-directe.txt",
}
FEATURES = ["ko", "filtres", "flou", "degrades", "keyframes", "smil", "masques", "chemins", "textes"]


def lines(path):
    if not os.path.isfile(path):
        return []
    with open(path, encoding="utf-8", errors="replace") as f:
        return [line.rstrip("\r\n") for line in f]


def read_holos(raw):
    features, passes = {}, {}
    for line in lines(os.path.join(raw, "android-holo-cout.txt")):
        m = MARK.search(line)
        if not m:
            continue
        parts = m.group(1).split(",")
        if parts[0] == "holo-svg" and len(parts) >= 12:
            features[parts[1]] = {"titre": parts[2], **{k: int(v) for k, v in zip(FEATURES, parts[3:12])}}
        elif parts[0] == "holo-pass" and len(parts) == 6:
            # holo-pass, passage, id, rafraîchissement, enregistrement, rastérisation
            passes.setdefault(parts[2], {})[int(parts[1])] = [float(x) for x in parts[3:6]]
    return features, passes


def pearson(xs, ys):
    if len(xs) < 3 or statistics.pstdev(xs) == 0 or statistics.pstdev(ys) == 0:
        return float("nan")
    mx, my = statistics.fmean(xs), statistics.fmean(ys)
    cov = sum((x - mx) * (y - my) for x, y in zip(xs, ys))
    return cov / (len(xs) * statistics.pstdev(xs) * statistics.pstdev(ys))


def build_rows(features, passes):
    rows = []
    for hid, samples in passes.items():
        feat = features.get(hid, {"titre": hid, **{k: 0 for k in FEATURES}})
        # Passages 2 à 4 (le premier chauffe) ; repli sur ce qui existe.
        keep = [p for p in sorted(samples) if p >= 2] or sorted(samples)
        total = {p: samples[p][1] + samples[p][2] for p in samples}
        med = lambda key: statistics.median([samples[p][key] for p in keep])
        totals_keep = [total[p] for p in keep]
        rows.append({
            "id": hid, **feat,
            "refresh": med(0), "record": med(1), "raster": med(2),
            "total": statistics.median(totals_keep),
            "passages": [total.get(p, float("nan")) for p in (1, 2, 3, 4)],
            "ecart": max(totals_keep) - min(totals_keep),
        })
    rows.sort(key=lambda r: -r["total"])
    for i, r in enumerate(rows, 1):
        r["rang"] = i
    return rows


def write_csv(rows, out):
    with open(os.path.join(out, "holo-cout.csv"), "w", encoding="utf-8", newline="") as f:
        w = csv.writer(f)
        w.writerow(["rang", "id", "titre", "ko", "filtres", "flou", "degres", "keyframes", "smil", "masques", "chemins",
                    "textes", "rafraichissement_ms", "enregistrement_ms", "rasterisation_ms", "total_ms",
                    "passage1_ms", "passage2_ms", "passage3_ms", "passage4_ms", "ecart_passages_2_a_4_ms"])
        for r in rows:
            w.writerow([r["rang"], r["id"], r["titre"], r["ko"], r["filtres"], r["flou"], r["degrades"], r["keyframes"],
                        r["smil"], r["masques"], r["chemins"], r["textes"], f"{r['refresh']:.3f}", f"{r['record']:.3f}",
                        f"{r['raster']:.3f}", f"{r['total']:.3f}", *[f"{x:.3f}" for x in r["passages"]], f"{r['ecart']:.3f}"])


def summary(rows, sha):
    out = [f"# Mesures d’hologramme (chemin d’export réel, N = 2) · commit {sha}", ""]
    if not rows:
        out.append("Aucune mesure lue dans le journal.")
        return "\n".join(out) + "\n"
    n = len(rows)
    out.append(f"{n} hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,")
    out.append("médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.")
    out.append("")
    out.append("## Dix plus lourds")
    out.append("")
    out.append("| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |")
    out.append("|---|---|---|---|---|---|---|---|---|---|")
    top = rows[:10]
    for r in top:
        out.append(f"| {r['rang']} | {r['id']} | {r['total']:.1f} | {r['refresh']:.1f} | {r['record']:.1f} | {r['raster']:.1f} | "
                   f"{r['filtres']} | {r['flou']} | {r['degrades']} | {r['ko']} |")
    out.append("")
    out.append("### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)")
    out.append("")
    for key, label in [("filtres", "filtres"), ("flou", "flous gaussiens"), ("degrades", "dégradés"),
                       ("keyframes", "@keyframes"), ("smil", "<animate (SMIL)"), ("masques", "masques/découpes"),
                       ("chemins", "chemins"), ("textes", "textes"), ("ko", "Ko")]:
        t = statistics.fmean([r[key] for r in top])
        a = statistics.fmean([r[key] for r in rows])
        out.append(f"- {label} : moyenne {t:.1f} dans le top 10, {a:.1f} sur les cent.")
    out.append("")
    corr = []
    for key in ["ko", "filtres", "flou", "degrades", "keyframes", "chemins", "textes"]:
        corr.append(f"{key} r={pearson([r[key] for r in rows], [r['total'] for r in rows]):.2f}")
    out.append("Corrélation (Pearson) entre le temps total et : " + ", ".join(corr) + ".")
    out.append("")
    out.append("## CPU-020 et CPU-062")
    out.append("")
    for hid in ("cpu-020", "cpu-062"):
        match = [r for r in rows if r["id"].startswith(hid + "-")]
        if not match:
            out.append(f"- {hid} : absent du journal.")
            continue
        r = match[0]
        out.append(f"- {r['id']} ({r['titre']}) : rang {r['rang']} sur {n}, total {r['total']:.1f} ms "
                   f"(rafraîchissement {r['refresh']:.1f}, enregistrement {r['record']:.1f}, rastérisation {r['raster']:.1f}) ; "
                   f"{r['ko']} Ko, {r['filtres']} filtres, {r['degrades']} dégradés, {r['chemins']} chemins, {r['textes']} textes.")
    out.append("")
    out.append("## Écart entre deux passages")
    out.append("")
    for a_, b_ in [(1, 2), (2, 3), (3, 4)]:
        diffs = [abs(r["passages"][b_ - 1] - r["passages"][a_ - 1]) for r in rows
                 if r["passages"][a_ - 1] == r["passages"][a_ - 1] and r["passages"][b_ - 1] == r["passages"][b_ - 1]]
        if diffs:
            out.append(f"- passage {a_} → {b_} : écart médian {statistics.median(diffs):.1f} ms, maximal {max(diffs):.1f} ms par hologramme.")
    spreads = [r["ecart"] for r in rows]
    worst = max(rows, key=lambda r: r["ecart"])
    out.append(f"- max − min sur les passages 2 à 4 : médiane {statistics.median(spreads):.1f} ms, "
               f"maximale {worst['ecart']:.1f} ms ({worst['id']}).")
    out.append("")
    return "\n".join(out) + "\n"


def copy_results(raw, out):
    for src, dst in PHASES.items():
        keep = []
        for line in lines(os.path.join(raw, src)):
            m = RESULT.search(line)
            if m:
                keep.append(m.group(1))
        with open(os.path.join(out, dst), "w", encoding="utf-8") as f:
            f.write("\n".join(keep) + ("\n" if keep else "(aucun résultat lu dans le journal)\n"))


def main():
    raw, out, sha = sys.argv[1], sys.argv[2], sys.argv[3] if len(sys.argv) > 3 else "inconnu"
    os.makedirs(out, exist_ok=True)
    features, passes = read_holos(raw)
    rows = build_rows(features, passes) if passes else []
    write_csv(rows, out) if rows else None
    with open(os.path.join(out, "holo-cout-resume.md"), "w", encoding="utf-8") as f:
        f.write(summary(rows, sha))
    copy_results(raw, out)
    print(f"{len(rows)} hologrammes, {sum(len(v) for v in passes.values())} mesures, dossier {out}")


if __name__ == "__main__":
    main()

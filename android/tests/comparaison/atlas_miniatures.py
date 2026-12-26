"""Mesure des images des packs Atlas (CI) : dimensions réelles, poids, et aptitude à un affichage en grand.

Usage : atlas_miniatures.py packs-index.json DOSSIER_ZIP rapport.md rapport.json

DOSSIER_ZIP contient les ZIP téléchargés et vérifiés (nom = nom du fichier de l’index). Les dimensions sont lues
dans l’en-tête des fichiers (PNG IHDR, JPEG SOF), sans décoder l’image.

Critère d’affichage en grand : sur un Redmi 1080 × 2400, une carte pleine largeur occupe environ 1000 px physiques.
Une image plus étroite est agrandie, donc floue. Le seuil retenu est 1000 px de large (1:1 sur la carte).
"""
import json
import os
import re
import statistics
import struct
import sys
import zipfile

SEUIL_LARGEUR = 1000
PNG_SIG = b"\x89PNG\r\n\x1a\n"


def dimensions(data):
    """(largeur, hauteur, format) ou None."""
    if data[:8] == PNG_SIG and data[12:16] == b"IHDR":
        w, h = struct.unpack(">II", data[16:24])
        return w, h, "png"
    if data[:2] == b"\xff\xd8":
        i = 2
        while i + 9 < len(data):
            if data[i] != 0xFF:
                i += 1
                continue
            marker = data[i + 1]
            if marker in (0xD8, 0x01) or 0xD0 <= marker <= 0xD7 or marker == 0xFF:
                i += 2 if marker != 0xFF else 1
                continue
            length = struct.unpack(">H", data[i + 2:i + 4])[0]
            if 0xC0 <= marker <= 0xCF and marker not in (0xC4, 0xC8, 0xCC):
                h, w = struct.unpack(">HH", data[i + 5:i + 9])
                return w, h, "jpeg"
            i += 2 + length
    return None


VIEWBOX = re.compile(rb'viewBox\s*=\s*["\']\s*[-\d.]+[\s,]+[-\d.]+[\s,]+([\d.]+)[\s,]+([\d.]+)')


def svg_size(head):
    """Dimensions nominales d’un SVG (viewBox), sans rastérisation. None si absentes."""
    m = VIEWBOX.search(head)
    if not m:
        return None
    return round(float(m.group(1))), round(float(m.group(2))), "svg"


def analyse_zip(path):
    items = []
    with zipfile.ZipFile(path) as z:
        for info in z.infolist():
            if info.is_dir():
                continue
            ext = os.path.splitext(info.filename)[1].lower()
            if ext not in (".png", ".jpg", ".jpeg", ".webp", ".svg"):
                continue
            head = z.open(info).read(64 * 1024)
            d = svg_size(head) if ext == ".svg" else dimensions(head)
            items.append({
                "nom": info.filename,
                "octets": info.file_size,
                "largeur": d[0] if d else None,
                "hauteur": d[1] if d else None,
                "format": d[2] if d else ext[1:],
            })
    return items


def stats(items):
    png = [i for i in items if i["largeur"] is not None and i["format"] != "svg"]
    if not png:
        octets = [i["octets"] for i in items]
        return {"images": len(items), "mesurees": 0, "octets_mediane": statistics.median(octets) if octets else 0,
                "octets_max": max(octets) if octets else 0, "octets_total": sum(octets),
                "formats_comptes": {i["format"]: 1 for i in items}}
    largeurs = [i["largeur"] for i in png]
    hauteurs = [i["hauteur"] for i in png]
    octets = [i["octets"] for i in items]
    formats = {}
    for i in items:
        formats[i["format"]] = formats.get(i["format"], 0) + 1
    return {
        "formats_comptes": formats,
        "images": len(items),
        "mesurees": len(png),
        "largeur_min": min(largeurs), "largeur_mediane": statistics.median(largeurs), "largeur_max": max(largeurs),
        "hauteur_min": min(hauteurs), "hauteur_mediane": statistics.median(hauteurs), "hauteur_max": max(hauteurs),
        "octets_mediane": statistics.median(octets), "octets_max": max(octets), "octets_total": sum(octets),
        "sous_seuil": sum(1 for x in largeurs if x < SEUIL_LARGEUR),
        "formats": sorted({i["format"] for i in items}),
    }


def main():
    index_path, dossier, md_path, json_path = sys.argv[1:5]
    index = json.load(open(index_path, encoding="utf-8"))
    rapport = {"packs": [], "schema_version": index.get("schema_version")}
    tout_miniatures, tout_packs = [], []
    for pack in index["packs"]:
        entree = {"slug": pack["slug"], "domaine": pack.get("domain_id"), "hologrammes": pack.get("hologram_count")}
        for cle, sortie in (("miniatures", "miniatures"), ("zip", "pack")):
            nom = os.path.basename(pack["miniatures"]["url"]) if cle == "miniatures" else os.path.basename(pack["url"])
            chemin = os.path.join(dossier, nom)
            if not os.path.isfile(chemin):
                entree[sortie] = {"absent": nom}
                continue
            items = analyse_zip(chemin)
            entree[sortie] = stats(items)
            entree[sortie]["fichier"] = nom
            (tout_miniatures if cle == "miniatures" else tout_packs).extend(items)
        rapport["packs"].append(entree)
    rapport["miniatures_total"] = stats(tout_miniatures)
    rapport["packs_images_total"] = stats(tout_packs)
    svg = [i for i in tout_packs if i["format"] == "svg" and i["largeur"] is not None]
    if svg:
        rapport["svg_viewbox"] = {"min_l": min(i["largeur"] for i in svg), "max_l": max(i["largeur"] for i in svg),
                                  "min_h": min(i["hauteur"] for i in svg), "max_h": max(i["hauteur"] for i in svg),
                                  "nombre": len(svg)}
    with open(json_path, "w", encoding="utf-8") as stream:
        json.dump(rapport, stream, ensure_ascii=False, indent=2)

    md = ["# Images des packs Atlas (CI)\n",
          f"Seuil d’affichage en grand : largeur ≥ {SEUIL_LARGEUR} px (carte pleine largeur, Redmi 1080 × 2400).\n",
          "## Par domaine (miniatures)\n",
          "| domaine | images | largeur min / méd. / max | hauteur méd. | poids méd. | poids max | sous seuil |",
          "|---|---|---|---|---|---|---|"]
    for e in rapport["packs"]:
        m = e.get("miniatures", {})
        if "mesurees" not in m or m["mesurees"] == 0:
            md.append(f"| {e['slug']} | {m.get('images', 0)} | — | — | — | — | — |")
            continue
        md.append(f"| {e['slug']} | {m['images']} | {m['largeur_min']} / {m['largeur_mediane']} / {m['largeur_max']} | "
                  f"{m['hauteur_mediane']} | {m['octets_mediane'] / 1024:.1f} Ko | {m['octets_max'] / 1024:.1f} Ko | {m['sous_seuil']} |")
    md.append("\n## Images dans les packs (hors miniatures)\n")
    p = rapport["packs_images_total"]
    md.append(f"- {p.get('images', 0)} images ; formats : {p.get('formats_comptes', {})}")
    md.append(f"- poids médian {p.get('octets_mediane', 0) / 1024:.1f} Ko, max {p.get('octets_max', 0) / 1024:.1f} Ko, "
              f"total {p.get('octets_total', 0) / 1048576:.2f} Mo")
    vb = rapport.get("svg_viewbox")
    if vb:
        md.append(f"- viewBox des SVG : largeur {vb['min_l']}–{vb['max_l']}, hauteur {vb['min_h']}–{vb['max_h']} "
                  f"(unités nominales ; vectoriel, sans seuil en pixels)")
    if p.get("mesurees", 0):
        md.append(f"- images bitmap : {p['mesurees']}, largeur min / méd. / max : {p['largeur_min']} / {p['largeur_mediane']} / {p['largeur_max']} px")
    t = rapport["miniatures_total"]
    if t.get("mesurees"):
        md.append(f"\nMiniatures : {t['images']} images, {t['octets_total'] / 1048576:.2f} Mo au total.")
    open(md_path, "w", encoding="utf-8").write("\n".join(md) + "\n")
    print("\n".join(md))


if __name__ == "__main__":
    main()

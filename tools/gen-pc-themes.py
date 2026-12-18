#!/usr/bin/env python3
"""Génère linux/src/themes.inc depuis src/ui/styles/themes.css (source commune Android et PC).

Usage : python3 tools/gen-pc-themes.py  (réécrit linux/src/themes.inc)
Les noms des jetons suivent l’ordre de tokenNames dans linux/src/window.cpp (applyTheme).
"""
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
CSS = (ROOT / "src/ui/styles/themes.css").read_text(encoding="utf-8")
OUT = ROOT / "linux/src/themes.inc"

# Thèmes exposés sur PC, dans l’ordre du sélecteur (identifiant CSS, libellé affiché).
THEMES = [
    ("noir-rouge", "Noir mat · rouge (par défaut)"),
    ("actuel", "1 · Actuel (violet)"),
    ("eminence-clair", "2 · Eminence clair"),
    ("eminence-sombre", "3 · Eminence sombre"),
    ("pastel", "4 · Pastel"),
    ("papier", "5 · Papier journal"),
    ("minimaliste", "6 · Minimaliste"),
    ("ocean", "7 · Océan"),
    ("foret", "8 · Forêt"),
    ("retro", "9 · Rétro"),
    ("safran", "10 · Safran"),
]

# Jetons CSS (nom --css) dans l’ordre des colonnes de la table C++.
TOKENS = [
    "bg", "surface", "surface-2", "border", "text", "text-strong", "muted", "muted-text",
    "accent", "accent-text", "accent-2", "danger", "ok", "warn", "focus",
    "term-bg", "term-bord", "radius", "radius-lg", "violet", "violet-fill", "term-bar",
]

def block(theme):
    m = re.search(r'\[data-theme="%s"\]\s*\{([^}]+)\}' % re.escape(theme), CSS)
    if not m:
        raise SystemExit(f"thème absent de themes.css : {theme}")
    return {k: v.strip() for k, v in re.findall(r"--([\w-]+):\s*([^;]+);", m.group(1))}

lines = [
    "// Généré par tools/gen-pc-themes.py depuis src/ui/styles/themes.css (ne pas modifier à la main).",
    "// Ordre des jetons : voir tokenNames dans applyTheme() (window.cpp). Les jetons violet et violet-fill",
    "// servent au bouton primaire, comme sur Android ; term-bar à la barre du terminal.",
    "const ThemeTokens themeTable[] = {",
]
for theme, label in THEMES:
    values = block(theme)
    row = []
    for token in TOKENS:
        if token not in values:
            # Jeton absent d’un thème : repli sur l’accent (violet et violet-fill), comme Android.
            fallback = {"violet": "accent", "violet-fill": "accent", "term-bar": "term-bg"}.get(token)
            if not fallback:
                raise SystemExit(f"jeton absent : {theme} --{token}")
            values[token] = values[fallback]
        v = values[token]
        row.append(f'"{v}"')
    lines.append(f'    {{"{theme}", "{label}", {{{", ".join(row)}}}}},')
lines.append("};")
OUT.write_text("\n".join(lines) + "\n", encoding="utf-8")
print(f"écrit : {OUT.relative_to(ROOT)} ({len(THEMES)} thèmes, {len(TOKENS)} jetons)")

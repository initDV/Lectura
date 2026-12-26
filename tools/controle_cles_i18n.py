#!/usr/bin/env python3
"""Contrôle : chaque clé littérale t("…") de l’application Android existe dans les tables i18n.

Une clé absente s’affiche brute à l’écran. Les clés construites par concaténation (t("mv."+f)) ne sont pas
littérales : elles sont ignorées ici, leurs suffixes doivent être vérifiés à part.
Usage : python3 tools/controle_cles_i18n.py   (code 1 si une clé manque)
"""
import glob
import os
import re
import sys

RACINE = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SOURCES = os.path.join(RACINE, "android", "src", "io", "github", "initdv", "lectura")
TABLES = ["src/i18n/fr.js", "src/i18n/fr-reglages.js", "src/i18n/en.js", "src/i18n/en-settings.js", "android/assets.mjs"]
APPEL = re.compile(r'\bt\(\s*"([A-Za-z0-9_.]+)"\s*[,)]')


def main():
    definies = set()
    for rel in TABLES:
        with open(os.path.join(RACINE, rel), encoding="utf-8") as f:
            definies |= set(re.findall(r"['\"]([A-Za-z0-9_.]+)['\"]\s*:", f.read()))
    manquantes = {}
    for fichier in glob.glob(os.path.join(SOURCES, "**", "*.java"), recursive=True):
        with open(fichier, encoding="utf-8") as f:
            for cle in APPEL.findall(f.read()):
                if cle not in definies:
                    manquantes.setdefault(cle, set()).add(os.path.basename(fichier))
    if manquantes:
        for cle in sorted(manquantes):
            print("ECHEC clé absente : %s (%s)" % (cle, ", ".join(sorted(manquantes[cle]))))
        print("RESULTAT : %d clé(s) absente(s)." % len(manquantes))
        return 1
    print("OK    toutes les clés t(\"…\") littérales existent dans les tables i18n.")
    return 0


if __name__ == "__main__":
    sys.exit(main())

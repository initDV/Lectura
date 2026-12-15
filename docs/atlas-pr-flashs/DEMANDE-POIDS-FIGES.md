# Demande côté Atlas : champ optionnel de poids figés (phase C)

**Statut : brouillon, non envoyé.** Aucune modification côté Lectura n'est faite pour cette demande. Le planificateur de Lectura n'existe pas encore.

## Objet

Ajouter un champ **optionnel** de poids figés, pour que les résultats du planificateur d'hologrammes restent stables d'une version à l'autre.

## Proposition

- **Emplacement à confirmer** : (a) dans chaque entrée d'hologramme du catalogue `catalog/<domaine>-catalog.json`, ou (b) dans `catalog/packs-index.json`. La proposition préférée est (a), car l'index ne décrit que les packs, pas leurs hologrammes.
- **Nom** : `poids_planificateur`, nombre réel positif. Absent = valeur par défaut calculée par Lectura.
- **Schéma** : `schema_version` reste à `1`. Le champ est optionnel : les fichiers existants restent valides sans modification.
- **Validation** : `tooling/validate_atlas.py` vérifie seulement que la valeur est un nombre positif, si elle est présente.
- **Pas de changement** des SVG, des identifiants, des déclencheurs ni des miniatures. Donc pas de nouvelle version de pack à produire pour ce seul ajout.

## Ce que cela ne fait pas

- Aucun quota ni plafond : la densité reste proportionnelle au texte (décision du 2026-12-15).
- Aucun effet sur le contrôle des flashs.

## Questions à trancher avant envoi

1. Emplacement : catalogue (a) ou index (b) ?
2. Le poids est-il par hologramme seulement, ou aussi par domaine ?

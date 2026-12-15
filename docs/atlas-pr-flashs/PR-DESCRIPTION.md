# Atlas : contrôle des flashs des hologrammes (B2 à B4)

**Statut : préparée, non ouverte.** La branche de la pull request n'est pas créée : elle devra être validée par l'utilisateur (voir « Décision requise »). Aucune release n'est publiée.

## Ce que fait la PR

- `tooling/check_flashes.py` : contrôle les animations SVG des hologrammes (WCAG 2.3.1). Règle : **au plus 3 flashs dans une seconde**, sans exemption.
  - Un flash = paire de variations significatives (au moins 10 %) de sens opposé. Opacité, ou luminance relative pour `fill`, `stroke`, `color`.
  - Les variations de même sens consécutives sont fusionnées : un changement progressif en petites étapes ne contourne pas le seuil.
  - Un saut instantané compte (c'est le pire cas).
  - Fail-closed : une animation illisible (sans `@keyframes`, sans durée, direction inverse, couleur nommée) fait échouer le contrôle.
- `tests/test_flashes.py` : 12 tests (cas négatifs, cas limites, SMIL, animations illisibles, et tous les hologrammes publiés).
- `.github/workflows/validate.yml` : étape bloquante sur chaque PR et push.
- `.github/workflows/release-processor-pack.yml` : étape bloquante avant la construction des packs. Aucune publication sans ce contrôle.
- `tooling/README.md` : une ligne de documentation.

## Résultats mesurés (branche `main` 6b98039, lecture seule)

- 400 SVG d'hologrammes : **0 échec**, pire cas **1 flash par seconde**.
- 267 animations d'opacité mesurées. Les animations `stroke-dashoffset` et `transform` ne changent pas la luminance : elles ne sont pas comptées.
- Cas négatifs (doivent échouer) : stroboscope 4/s, flash rapide 4/s, SMIL 5/s, couleur 4/s, progressif en petites étapes 5/s, saut instantané : **tous échouent**.
- Cas limites (doivent passer) : 2,5 flashs/s (pile 3), glow lent de l'Atlas (2,4 s) : **passent**.
- Suite de tests Atlas complète : **36 tests OK**.
- Le patch s'applique proprement sur `main` 6b98039.

## Limites (à lire avant de valider)

- Une animation est mesurée seule. Deux animations superposées sur le même élément ne sont pas additionnées.
- Le contrôle est plus strict que WCAG : surfaces et rouge saturé ne sont pas exemptés.
- Le rendu réel n'est pas testé : le contrôle lit le SVG, il ne rend pas l'image. Une vérification par outil de rendu reste souhaitable pour une certification.
- Aucun SVG publié n'est modifié par cette PR. Aucune correction n'était nécessaire (0 échec). Le cas « corrections par PR Atlas » reste sans objet tant qu'un échec n'apparaît pas.

## Décision requise

Ouvrir la PR exige une branche dans `initDV/atlas`. Cette branche est en dehors de la branche de session Lectura. Elle n'a pas été créée. Confirmer le nom de branche, ou ouvrir la PR soi-même à partir de `atlas-flashs.patch`.

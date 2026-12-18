# Mesures d’hologramme (chemin d’export réel, N = 2) · commit d18e485afb7cdbcc453489dc5675a8bc53b56be5

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-037-ensembles-voies-tags | 37.6 | 24.5 | 24.7 | 12.7 | 2 | 2 | 8 | 10 |
| 2 | cpu-001-system-overview | 36.4 | 25.7 | 26.4 | 1.9 | 2 | 2 | 22 | 28 |
| 3 | cpu-039-mesi-coherence | 33.1 | 21.0 | 21.1 | 11.9 | 2 | 2 | 32 | 34 |
| 4 | cpu-084-case-airflow-noise | 32.4 | 21.3 | 21.5 | 11.0 | 2 | 2 | 10 | 10 |
| 5 | cpu-093-identify-linux-cpu | 31.7 | 20.7 | 20.9 | 11.0 | 2 | 2 | 8 | 10 |
| 6 | cpu-095-cpu-100-percent | 31.6 | 20.1 | 20.2 | 11.4 | 2 | 2 | 14 | 12 |
| 7 | cpu-056-extensions-vectorielles | 31.5 | 16.4 | 16.6 | 13.6 | 2 | 2 | 8 | 11 |
| 8 | cpu-078-resource-bottleneck | 31.4 | 19.4 | 19.6 | 11.8 | 2 | 2 | 12 | 13 |
| 9 | cpu-096-no-post-diagnostic | 31.1 | 18.6 | 19.1 | 11.4 | 2 | 2 | 12 | 15 |
| 10 | cpu-090-install-remove-socket | 31.1 | 19.4 | 19.5 | 11.6 | 2 | 2 | 10 | 14 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 13.6 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.4 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 3.2 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.8 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 15.7 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.20, filtres r=0.20, flou r=0.20, degrades r=0.06, keyframes r=-0.10, chemins r=-0.15, textes r=0.16.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 99 sur 100, total 17.3 ms (rafraîchissement 4.5, enregistrement 4.7, rastérisation 12.8) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 57 sur 100, total 24.1 ms (rafraîchissement 11.7, enregistrement 11.9, rastérisation 11.3) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 3.0 ms, maximal 22.4 ms par hologramme.
- passage 2 → 3 : écart médian 2.1 ms, maximal 19.0 ms par hologramme.
- passage 3 → 4 : écart médian 2.7 ms, maximal 32.0 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 4.6 ms, maximale 32.0 ms (cpu-016-registre-etat-drapeaux).


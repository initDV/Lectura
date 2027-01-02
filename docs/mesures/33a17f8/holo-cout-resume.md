# Mesures d’hologramme (chemin d’export réel, N = 2) · commit 33a17f8725a24fa42bdfba87c4fbdfef158db5af

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-037-ensembles-voies-tags | 52.0 | 47.2 | 47.4 | 4.5 | 2 | 2 | 8 | 10 |
| 2 | cpu-097-bent-pins-socket-damage | 46.4 | 29.1 | 29.3 | 17.9 | 2 | 2 | 13 | 18 |
| 3 | cpu-006-socket-detrompeur | 42.6 | 27.9 | 28.1 | 14.7 | 2 | 2 | 11 | 13 |
| 4 | cpu-095-cpu-100-percent | 42.1 | 22.2 | 22.4 | 20.1 | 2 | 2 | 14 | 12 |
| 5 | cpu-078-resource-bottleneck | 41.8 | 23.3 | 23.6 | 4.2 | 2 | 2 | 12 | 13 |
| 6 | cpu-039-mesi-coherence | 41.5 | 22.1 | 22.5 | 18.2 | 2 | 2 | 32 | 34 |
| 7 | cpu-082-thermal-paste-contact | 41.4 | 23.4 | 23.7 | 19.2 | 2 | 2 | 10 | 10 |
| 8 | cpu-032-l1-data-cache | 41.1 | 24.1 | 24.4 | 16.7 | 2 | 2 | 21 | 20 |
| 9 | cpu-063-pcie-cpu-lanes | 41.0 | 21.2 | 21.5 | 16.9 | 2 | 2 | 11 | 13 |
| 10 | cpu-096-no-post-diagnostic | 40.1 | 21.8 | 22.1 | 16.6 | 2 | 2 | 12 | 15 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 14.4 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.6 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 2.3 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.7 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 15.8 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.06, filtres r=0.25, flou r=0.25, degrades r=-0.07, keyframes r=-0.12, chemins r=-0.17, textes r=0.03.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 100 sur 100, total 19.8 ms (rafraîchissement 7.1, enregistrement 7.3, rastérisation 13.2) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 71 sur 100, total 30.0 ms (rafraîchissement 13.9, enregistrement 14.2, rastérisation 14.0) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 4.2 ms, maximal 43.0 ms par hologramme.
- passage 2 → 3 : écart médian 4.5 ms, maximal 18.8 ms par hologramme.
- passage 3 → 4 : écart médian 4.1 ms, maximal 31.5 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 6.1 ms, maximale 34.8 ms (cpu-001-system-overview).


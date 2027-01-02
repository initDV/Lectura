# Mesures d’hologramme (chemin d’export réel, N = 2) · commit 375aad1d9244a2bcfceb99f17fb272647809d4a3

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-007-wafer-dies-rendement | 38.3 | 19.5 | 19.6 | 22.6 | 2 | 2 | 18 | 19 |
| 2 | cpu-093-identify-linux-cpu | 37.4 | 26.0 | 26.2 | 11.2 | 2 | 2 | 8 | 10 |
| 3 | cpu-095-cpu-100-percent | 31.8 | 19.2 | 19.4 | 11.6 | 2 | 2 | 14 | 12 |
| 4 | cpu-097-bent-pins-socket-damage | 30.4 | 19.1 | 19.3 | 11.5 | 2 | 2 | 13 | 18 |
| 5 | cpu-085-aio-liquid-loop | 29.8 | 18.7 | 18.9 | 10.9 | 2 | 2 | 11 | 13 |
| 6 | cpu-015-registres-generaux | 29.0 | 18.8 | 19.0 | 10.8 | 2 | 2 | 20 | 24 |
| 7 | cpu-073-turbo-boost | 29.0 | 18.6 | 18.8 | 9.6 | 2 | 2 | 15 | 15 |
| 8 | cpu-098-spectre-speculative-execution | 28.9 | 17.8 | 18.0 | 10.9 | 2 | 2 | 9 | 14 |
| 9 | cpu-084-case-airflow-noise | 28.9 | 18.1 | 18.2 | 10.6 | 2 | 2 | 10 | 10 |
| 10 | cpu-070-reset-vector-post | 28.7 | 17.9 | 18.1 | 10.4 | 2 | 2 | 11 | 11 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 12.9 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.4 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 2.6 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.8 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 14.6 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.08, filtres r=0.18, flou r=0.18, degrades r=-0.07, keyframes r=-0.14, chemins r=-0.15, textes r=0.13.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 99 sur 100, total 16.2 ms (rafraîchissement 5.3, enregistrement 5.5, rastérisation 11.7) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 81 sur 100, total 19.9 ms (rafraîchissement 10.4, enregistrement 10.5, rastérisation 9.3) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 2.5 ms, maximal 55.9 ms par hologramme.
- passage 2 → 3 : écart médian 2.4 ms, maximal 16.6 ms par hologramme.
- passage 3 → 4 : écart médian 2.3 ms, maximal 22.3 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 3.5 ms, maximale 30.9 ms (cpu-007-wafer-dies-rendement).


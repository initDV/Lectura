# Mesures d’hologramme (chemin d’export réel, N = 2) · commit c4642d3cc8cc92923f3140a1a4a30f6117197c86

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-093-identify-linux-cpu | 40.3 | 27.6 | 27.8 | 11.5 | 2 | 2 | 8 | 10 |
| 2 | cpu-030-speculation-retour-arriere | 33.6 | 20.1 | 20.3 | 13.3 | 2 | 2 | 26 | 22 |
| 3 | cpu-067-nvme-dma | 31.9 | 20.7 | 20.9 | 11.0 | 2 | 2 | 11 | 12 |
| 4 | cpu-095-cpu-100-percent | 31.6 | 19.4 | 19.6 | 11.4 | 2 | 2 | 14 | 12 |
| 5 | cpu-037-ensembles-voies-tags | 30.9 | 18.9 | 19.0 | 12.9 | 2 | 2 | 8 | 10 |
| 6 | cpu-032-l1-data-cache | 30.7 | 19.9 | 20.0 | 10.7 | 2 | 2 | 21 | 20 |
| 7 | cpu-065-cpu-chipset-link | 30.7 | 19.1 | 19.3 | 11.4 | 2 | 2 | 9 | 9 |
| 8 | cpu-075-latency-throughput | 30.7 | 18.6 | 18.8 | 11.9 | 2 | 2 | 15 | 10 |
| 9 | cpu-070-reset-vector-post | 30.2 | 18.3 | 18.4 | 11.6 | 2 | 2 | 11 | 11 |
| 10 | cpu-084-case-airflow-noise | 30.1 | 19.9 | 20.1 | 11.4 | 2 | 2 | 10 | 10 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 13.3 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.2 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 2.2 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.9 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 12.6 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.08, filtres r=0.26, flou r=0.26, degrades r=0.06, keyframes r=-0.10, chemins r=-0.17, textes r=0.17.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 100 sur 100, total 15.4 ms (rafraîchissement 5.0, enregistrement 5.1, rastérisation 10.1) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 74 sur 100, total 23.3 ms (rafraîchissement 12.1, enregistrement 12.3, rastérisation 11.0) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 2.6 ms, maximal 29.4 ms par hologramme.
- passage 2 → 3 : écart médian 2.5 ms, maximal 22.0 ms par hologramme.
- passage 3 → 4 : écart médian 1.8 ms, maximal 17.0 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 3.4 ms, maximale 24.0 ms (cpu-067-nvme-dma).


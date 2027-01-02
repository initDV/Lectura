# Mesures d’hologramme (chemin d’export réel, N = 2) · commit 8e9ca9b0d71dba051c7ae9c92680fec3208b2d5d

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-001-system-overview | 46.7 | 37.3 | 38.4 | 8.3 | 2 | 2 | 22 | 28 |
| 2 | cpu-024-cycle-instruction | 33.2 | 12.4 | 12.6 | 21.4 | 2 | 2 | 27 | 18 |
| 3 | cpu-093-identify-linux-cpu | 30.2 | 18.4 | 18.7 | 12.4 | 2 | 2 | 8 | 10 |
| 4 | cpu-037-ensembles-voies-tags | 28.6 | 15.4 | 15.6 | 13.0 | 2 | 2 | 8 | 10 |
| 5 | cpu-064-memory-channels | 28.6 | 12.1 | 12.3 | 13.1 | 2 | 2 | 17 | 19 |
| 6 | cpu-084-case-airflow-noise | 27.2 | 13.5 | 13.7 | 13.5 | 2 | 2 | 10 | 10 |
| 7 | cpu-095-cpu-100-percent | 27.0 | 15.8 | 16.1 | 11.6 | 2 | 2 | 14 | 12 |
| 8 | cpu-090-install-remove-socket | 26.6 | 12.7 | 12.9 | 13.1 | 2 | 2 | 10 | 14 |
| 9 | cpu-067-nvme-dma | 26.4 | 14.2 | 14.4 | 13.1 | 2 | 2 | 11 | 12 |
| 10 | cpu-032-l1-data-cache | 26.1 | 14.7 | 14.9 | 11.5 | 2 | 2 | 21 | 20 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 14.8 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.9 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 4.2 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.7 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 15.3 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.19, filtres r=0.17, flou r=0.17, degrades r=0.07, keyframes r=0.00, chemins r=0.07, textes r=0.02.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 99 sur 100, total 16.5 ms (rafraîchissement 4.4, enregistrement 4.7, rastérisation 12.0) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 81 sur 100, total 19.6 ms (rafraîchissement 8.6, enregistrement 8.8, rastérisation 10.8) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 1.8 ms, maximal 18.5 ms par hologramme.
- passage 2 → 3 : écart médian 1.8 ms, maximal 32.4 ms par hologramme.
- passage 3 → 4 : écart médian 2.3 ms, maximal 19.4 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 3.4 ms, maximale 32.4 ms (cpu-024-cycle-instruction).


# Mesures d’hologramme (chemin d’export réel, N = 2) · commit 90a6e91ba1aa8212a826427ef491c0da2d1c1347

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-007-wafer-dies-rendement | 32.1 | 12.9 | 13.0 | 19.6 | 2 | 2 | 18 | 19 |
| 2 | cpu-084-case-airflow-noise | 28.9 | 19.4 | 19.6 | 9.3 | 2 | 2 | 10 | 10 |
| 3 | cpu-037-ensembles-voies-tags | 28.1 | 16.1 | 16.3 | 9.7 | 2 | 2 | 8 | 10 |
| 4 | cpu-095-cpu-100-percent | 26.7 | 16.9 | 17.0 | 10.2 | 2 | 2 | 14 | 12 |
| 5 | cpu-001-system-overview | 26.5 | 16.4 | 17.4 | 9.1 | 2 | 2 | 22 | 28 |
| 6 | cpu-015-registres-generaux | 26.3 | 17.7 | 17.9 | 8.4 | 2 | 2 | 20 | 24 |
| 7 | cpu-032-l1-data-cache | 26.0 | 16.9 | 17.1 | 9.0 | 2 | 2 | 21 | 20 |
| 8 | cpu-093-identify-linux-cpu | 26.0 | 18.4 | 18.5 | 8.7 | 2 | 2 | 8 | 10 |
| 9 | cpu-067-nvme-dma | 25.9 | 16.4 | 16.5 | 8.1 | 2 | 2 | 11 | 12 |
| 10 | cpu-098-spectre-speculative-execution | 25.8 | 15.7 | 15.9 | 9.1 | 2 | 2 | 9 | 14 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 14.1 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.6 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 4.7 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.7 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 15.9 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.03, filtres r=0.22, flou r=0.22, degrades r=-0.05, keyframes r=-0.06, chemins r=-0.15, textes r=0.07.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 100 sur 100, total 13.9 ms (rafraîchissement 4.0, enregistrement 4.1, rastérisation 10.0) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 85 sur 100, total 18.1 ms (rafraîchissement 8.9, enregistrement 9.0, rastérisation 9.3) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 2.0 ms, maximal 20.1 ms par hologramme.
- passage 2 → 3 : écart médian 1.9 ms, maximal 31.9 ms par hologramme.
- passage 3 → 4 : écart médian 1.7 ms, maximal 28.4 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 3.2 ms, maximale 32.0 ms (cpu-017-compteur-programme).


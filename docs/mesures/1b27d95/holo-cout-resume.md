# Mesures d’hologramme (chemin d’export réel, N = 2) · commit 1b27d957c0eb38b37639399ce972fee5c1e1858d

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-001-system-overview | 43.4 | 35.1 | 35.2 | 7.5 | 2 | 2 | 22 | 28 |
| 2 | cpu-093-identify-linux-cpu | 35.4 | 23.1 | 23.2 | 11.5 | 2 | 2 | 8 | 10 |
| 3 | cpu-039-mesi-coherence | 35.1 | 22.6 | 22.8 | 8.8 | 2 | 2 | 32 | 34 |
| 4 | cpu-032-l1-data-cache | 33.5 | 21.7 | 21.9 | 11.1 | 2 | 2 | 21 | 20 |
| 5 | cpu-084-case-airflow-noise | 32.6 | 21.0 | 21.1 | 11.4 | 2 | 2 | 10 | 10 |
| 6 | cpu-067-nvme-dma | 32.4 | 20.0 | 20.2 | 11.8 | 2 | 2 | 11 | 12 |
| 7 | cpu-095-cpu-100-percent | 31.1 | 19.2 | 19.3 | 12.1 | 2 | 2 | 14 | 12 |
| 8 | cpu-070-reset-vector-post | 30.9 | 18.9 | 19.1 | 11.9 | 2 | 2 | 11 | 11 |
| 9 | cpu-085-aio-liquid-loop | 30.3 | 18.5 | 18.8 | 11.0 | 2 | 2 | 11 | 13 |
| 10 | cpu-098-spectre-speculative-execution | 30.2 | 20.0 | 20.2 | 11.4 | 2 | 2 | 9 | 14 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 14.9 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.6 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 4.0 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.7 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 16.4 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.24, filtres r=0.19, flou r=0.19, degrades r=0.09, keyframes r=-0.04, chemins r=-0.01, textes r=0.05.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 100 sur 100, total 17.4 ms (rafraîchissement 4.7, enregistrement 5.0, rastérisation 12.5) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 73 sur 100, total 22.0 ms (rafraîchissement 10.7, enregistrement 10.8, rastérisation 11.9) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 3.1 ms, maximal 33.8 ms par hologramme.
- passage 2 → 3 : écart médian 2.7 ms, maximal 51.8 ms par hologramme.
- passage 3 → 4 : écart médian 2.6 ms, maximal 21.7 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 4.9 ms, maximale 51.8 ms (cpu-001-system-overview).


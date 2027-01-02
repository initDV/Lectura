# Mesures d’hologramme (chemin d’export réel, N = 2) · commit 769dd5ebbf96cdb8872375b6af4c5eed7319757f

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-093-identify-linux-cpu | 34.3 | 22.9 | 23.1 | 11.3 | 2 | 2 | 8 | 10 |
| 2 | cpu-039-mesi-coherence | 34.2 | 21.8 | 22.0 | 12.9 | 2 | 2 | 32 | 34 |
| 3 | cpu-037-ensembles-voies-tags | 33.7 | 20.3 | 20.5 | 11.9 | 2 | 2 | 8 | 10 |
| 4 | cpu-084-case-airflow-noise | 33.6 | 22.4 | 22.7 | 11.8 | 2 | 2 | 10 | 10 |
| 5 | cpu-001-system-overview | 33.5 | 21.1 | 22.2 | 11.6 | 2 | 2 | 22 | 28 |
| 6 | cpu-078-resource-bottleneck | 32.9 | 23.9 | 24.1 | 11.8 | 2 | 2 | 12 | 13 |
| 7 | cpu-070-reset-vector-post | 32.3 | 19.7 | 19.9 | 12.4 | 2 | 2 | 11 | 11 |
| 8 | cpu-019-simd-lanes | 32.3 | 18.9 | 19.1 | 11.5 | 2 | 2 | 13 | 18 |
| 9 | cpu-058-apple-silicon-soc | 32.2 | 20.0 | 20.2 | 12.0 | 2 | 2 | 27 | 22 |
| 10 | cpu-067-nvme-dma | 31.4 | 23.5 | 23.7 | 9.3 | 2 | 2 | 11 | 12 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 15.4 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.6 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 5.6 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.7 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 16.8 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.10, filtres r=0.24, flou r=0.24, degrades r=0.02, keyframes r=-0.15, chemins r=-0.14, textes r=0.19.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 99 sur 100, total 16.1 ms (rafraîchissement 4.9, enregistrement 5.1, rastérisation 11.0) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 67 sur 100, total 24.0 ms (rafraîchissement 13.6, enregistrement 13.8, rastérisation 13.1) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 3.7 ms, maximal 30.6 ms par hologramme.
- passage 2 → 3 : écart médian 2.8 ms, maximal 40.3 ms par hologramme.
- passage 3 → 4 : écart médian 2.8 ms, maximal 35.7 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 5.1 ms, maximale 40.3 ms (cpu-031-cache-l1-instructions).


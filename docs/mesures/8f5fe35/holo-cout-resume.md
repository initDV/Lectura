# Mesures d’hologramme (chemin d’export réel, N = 2) · commit 8f5fe35b16155b40cec404c21298befa5be21118

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-031-cache-l1-instructions | 49.8 | 33.1 | 33.5 | 6.8 | 2 | 2 | 18 | 15 |
| 2 | cpu-084-case-airflow-noise | 46.1 | 29.6 | 30.4 | 15.7 | 2 | 2 | 10 | 10 |
| 3 | cpu-067-nvme-dma | 44.5 | 29.2 | 29.8 | 14.7 | 2 | 2 | 11 | 12 |
| 4 | cpu-063-pcie-cpu-lanes | 44.2 | 25.7 | 26.3 | 17.4 | 2 | 2 | 11 | 13 |
| 5 | cpu-039-mesi-coherence | 43.2 | 28.0 | 28.4 | 14.8 | 2 | 2 | 32 | 34 |
| 6 | cpu-078-resource-bottleneck | 41.9 | 26.8 | 27.4 | 14.5 | 2 | 2 | 12 | 13 |
| 7 | cpu-090-install-remove-socket | 40.6 | 25.2 | 25.6 | 14.8 | 2 | 2 | 10 | 14 |
| 8 | cpu-061-bus-address-data-control | 40.4 | 25.7 | 26.4 | 15.0 | 2 | 2 | 9 | 12 |
| 9 | cpu-003-substrat-interposeur | 40.3 | 21.8 | 22.1 | 13.6 | 2 | 2 | 15 | 13 |
| 10 | cpu-070-reset-vector-post | 40.2 | 24.9 | 25.4 | 14.8 | 2 | 2 | 11 | 11 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 13.9 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.4 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 3.0 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.8 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 14.7 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=-0.05, filtres r=0.15, flou r=0.15, degrades r=-0.06, keyframes r=-0.19, chemins r=-0.25, textes r=0.24.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 93 sur 100, total 23.1 ms (rafraîchissement 7.0, enregistrement 7.3, rastérisation 14.4) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 71 sur 100, total 30.2 ms (rafraîchissement 15.0, enregistrement 15.5, rastérisation 13.5) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 3.9 ms, maximal 72.7 ms par hologramme.
- passage 2 → 3 : écart médian 3.0 ms, maximal 44.6 ms par hologramme.
- passage 3 → 4 : écart médian 3.9 ms, maximal 47.1 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 6.9 ms, maximale 47.1 ms (cpu-032-l1-data-cache).


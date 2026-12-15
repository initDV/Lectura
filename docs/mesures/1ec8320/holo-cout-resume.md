# Mesures d’hologramme (chemin d’export réel, N = 2) · commit 1ec8320660e84f25160ab32873c9118023fa6b21

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-093-identify-linux-cpu | 35.1 | 24.0 | 24.5 | 10.6 | 2 | 2 | 8 | 10 |
| 2 | cpu-063-pcie-cpu-lanes | 34.9 | 18.8 | 19.5 | 14.1 | 2 | 2 | 11 | 13 |
| 3 | cpu-075-latency-throughput | 34.3 | 21.7 | 22.1 | 11.6 | 2 | 2 | 15 | 10 |
| 4 | cpu-067-nvme-dma | 34.2 | 20.5 | 21.0 | 13.7 | 2 | 2 | 11 | 12 |
| 5 | cpu-039-mesi-coherence | 33.5 | 18.7 | 19.4 | 13.7 | 2 | 2 | 32 | 34 |
| 6 | cpu-097-bent-pins-socket-damage | 33.0 | 20.3 | 20.8 | 11.4 | 2 | 2 | 13 | 18 |
| 7 | cpu-098-spectre-speculative-execution | 32.8 | 19.3 | 19.8 | 11.9 | 2 | 2 | 9 | 14 |
| 8 | cpu-032-l1-data-cache | 32.8 | 21.5 | 21.9 | 10.9 | 2 | 2 | 21 | 20 |
| 9 | cpu-084-case-airflow-noise | 32.6 | 19.7 | 20.3 | 13.6 | 2 | 2 | 10 | 10 |
| 10 | cpu-064-memory-channels | 32.5 | 19.2 | 19.8 | 12.7 | 2 | 2 | 17 | 19 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 14.7 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.6 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 2.7 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.7 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 16.0 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.11, filtres r=0.21, flou r=0.21, degrades r=0.02, keyframes r=-0.14, chemins r=-0.18, textes r=0.19.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 99 sur 100, total 19.8 ms (rafraîchissement 6.4, enregistrement 7.1, rastérisation 12.9) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 79 sur 100, total 24.4 ms (rafraîchissement 11.8, enregistrement 12.3, rastérisation 12.2) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 2.5 ms, maximal 54.5 ms par hologramme.
- passage 2 → 3 : écart médian 3.1 ms, maximal 66.5 ms par hologramme.
- passage 3 → 4 : écart médian 2.1 ms, maximal 71.2 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 4.6 ms, maximale 71.2 ms (cpu-078-resource-bottleneck).


# Mesures d’hologramme (chemin d’export réel, N = 2) · commit 3e3059e3a9904840b434f9918656f12b67d67e57

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-067-nvme-dma | 32.5 | 16.8 | 17.0 | 12.4 | 2 | 2 | 11 | 12 |
| 2 | cpu-095-cpu-100-percent | 31.0 | 16.0 | 16.2 | 14.6 | 2 | 2 | 14 | 12 |
| 3 | cpu-093-identify-linux-cpu | 30.6 | 16.6 | 16.8 | 13.8 | 2 | 2 | 8 | 10 |
| 4 | cpu-037-ensembles-voies-tags | 30.4 | 14.1 | 14.3 | 14.9 | 2 | 2 | 8 | 10 |
| 5 | cpu-078-resource-bottleneck | 29.6 | 14.6 | 14.8 | 12.6 | 2 | 2 | 12 | 13 |
| 6 | cpu-097-bent-pins-socket-damage | 28.7 | 14.1 | 14.4 | 15.4 | 2 | 2 | 13 | 18 |
| 7 | cpu-056-extensions-vectorielles | 27.9 | 13.3 | 13.5 | 14.5 | 2 | 2 | 8 | 11 |
| 8 | cpu-075-latency-throughput | 27.9 | 13.5 | 13.8 | 12.9 | 2 | 2 | 15 | 10 |
| 9 | cpu-042-smt-threads | 27.8 | 12.5 | 12.8 | 15.0 | 2 | 2 | 17 | 21 |
| 10 | cpu-032-l1-data-cache | 27.7 | 15.5 | 15.8 | 11.2 | 2 | 2 | 21 | 20 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 12.7 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.4 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 1.6 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.8 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 13.7 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=-0.11, filtres r=0.15, flou r=0.15, degrades r=-0.22, keyframes r=-0.21, chemins r=-0.30, textes r=0.20.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 93 sur 100, total 18.9 ms (rafraîchissement 4.5, enregistrement 4.7, rastérisation 14.3) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 40 sur 100, total 24.7 ms (rafraîchissement 9.3, enregistrement 9.5, rastérisation 14.7) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 2.3 ms, maximal 26.2 ms par hologramme.
- passage 2 → 3 : écart médian 2.0 ms, maximal 23.1 ms par hologramme.
- passage 3 → 4 : écart médian 2.4 ms, maximal 24.2 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 3.9 ms, maximale 24.2 ms (cpu-089-undervolting-stability).


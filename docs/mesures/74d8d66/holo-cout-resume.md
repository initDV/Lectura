# Mesures d’hologramme (chemin d’export réel, N = 2) · commit 74d8d669950d681536cbc7374a1904a0b39a444e

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-004-monolithique-chiplets | 37.0 | 8.6 | 8.7 | 28.2 | 2 | 2 | 22 | 18 |
| 2 | cpu-093-identify-linux-cpu | 35.7 | 25.3 | 25.5 | 11.4 | 2 | 2 | 8 | 10 |
| 3 | cpu-044-topologie-coeurs-clusters | 30.7 | 17.5 | 17.6 | 11.8 | 2 | 2 | 31 | 23 |
| 4 | cpu-037-ensembles-voies-tags | 29.6 | 17.6 | 17.8 | 11.3 | 2 | 2 | 8 | 10 |
| 5 | cpu-073-turbo-boost | 29.3 | 17.8 | 17.9 | 9.6 | 2 | 2 | 15 | 15 |
| 6 | cpu-067-nvme-dma | 29.3 | 18.3 | 18.5 | 11.1 | 2 | 2 | 11 | 12 |
| 7 | cpu-039-mesi-coherence | 28.6 | 17.1 | 17.3 | 10.3 | 2 | 2 | 32 | 34 |
| 8 | cpu-032-l1-data-cache | 28.5 | 17.2 | 17.4 | 10.6 | 2 | 2 | 21 | 20 |
| 9 | cpu-042-smt-threads | 28.5 | 18.1 | 18.3 | 10.7 | 2 | 2 | 17 | 21 |
| 10 | cpu-095-cpu-100-percent | 28.2 | 18.8 | 19.1 | 9.8 | 2 | 2 | 14 | 12 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 17.9 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 3.0 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 6.3 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.5 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 17.5 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.11, filtres r=0.13, flou r=0.13, degrades r=0.06, keyframes r=-0.11, chemins r=-0.04, textes r=0.09.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 90 sur 100, total 18.2 ms (rafraîchissement 6.1, enregistrement 6.3, rastérisation 11.9) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 91 sur 100, total 18.0 ms (rafraîchissement 10.3, enregistrement 10.6, rastérisation 6.3) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 2.1 ms, maximal 25.2 ms par hologramme.
- passage 2 → 3 : écart médian 3.0 ms, maximal 22.2 ms par hologramme.
- passage 3 → 4 : écart médian 2.7 ms, maximal 30.8 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 4.5 ms, maximale 30.8 ms (cpu-004-monolithique-chiplets).


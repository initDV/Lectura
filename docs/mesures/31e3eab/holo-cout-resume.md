# Mesures d’hologramme (chemin d’export réel, N = 2) · commit 31e3eab4bd85bfd440df2e6665562a5261a6efa7

70 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-070-reset-vector-post | 50.0 | 33.2 | 33.4 | 16.6 | 2 | 2 | 11 | 11 |
| 2 | cpu-061-bus-address-data-control | 33.0 | 19.9 | 20.0 | 12.5 | 2 | 2 | 9 | 12 |
| 3 | cpu-032-l1-data-cache | 32.9 | 20.1 | 20.3 | 12.7 | 2 | 2 | 21 | 20 |
| 4 | cpu-001-system-overview | 31.9 | 18.9 | 19.9 | 11.9 | 2 | 2 | 22 | 28 |
| 5 | cpu-037-ensembles-voies-tags | 31.6 | 20.5 | 20.6 | 10.9 | 2 | 2 | 8 | 10 |
| 6 | cpu-015-registres-generaux | 29.7 | 15.8 | 15.9 | 12.9 | 2 | 2 | 20 | 24 |
| 7 | cpu-067-nvme-dma | 29.3 | 18.5 | 18.6 | 11.2 | 2 | 2 | 11 | 12 |
| 8 | cpu-059-snapdragon-soc-mobile | 28.9 | 17.5 | 17.7 | 11.3 | 2 | 2 | 16 | 15 |
| 9 | cpu-065-cpu-chipset-link | 28.9 | 16.9 | 17.0 | 11.9 | 2 | 2 | 9 | 9 |
| 10 | cpu-029-branch-prediction | 28.9 | 15.9 | 16.1 | 12.8 | 2 | 2 | 14 | 19 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 14.1 dans le top 10, 17.6 sur les cent.
- @keyframes : moyenne 2.6 dans le top 10, 2.8 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 5.2 dans le top 10, 6.5 sur les cent.
- textes : moyenne 3.7 dans le top 10, 3.7 sur les cent.
- Ko : moyenne 16.0 dans le top 10, 16.5 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=-0.00, filtres r=0.09, flou r=0.09, degrades r=-0.12, keyframes r=-0.22, chemins r=-0.20, textes r=0.18.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 55 sur 70, total 21.6 ms (rafraîchissement 7.9, enregistrement 8.1, rastérisation 12.9) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 35 sur 70, total 24.8 ms (rafraîchissement 12.5, enregistrement 12.6, rastérisation 12.9) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 3.0 ms, maximal 14.5 ms par hologramme.
- passage 2 → 3 : écart médian 2.7 ms, maximal 38.0 ms par hologramme.
- passage 3 → 4 : écart médian 2.9 ms, maximal 43.4 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 5.4 ms, maximale 44.1 ms (cpu-001-system-overview).


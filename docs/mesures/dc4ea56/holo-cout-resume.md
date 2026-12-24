# Mesures d’hologramme (chemin d’export réel, N = 2) · commit dc4ea56fdcd45d2e55ac8087ec67882e715b634e

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-037-ensembles-voies-tags | 26.0 | 15.8 | 16.0 | 10.0 | 2 | 2 | 8 | 10 |
| 2 | cpu-001-system-overview | 25.7 | 9.9 | 10.5 | 15.2 | 2 | 2 | 22 | 28 |
| 3 | cpu-067-nvme-dma | 23.8 | 14.4 | 14.5 | 9.3 | 2 | 2 | 11 | 12 |
| 4 | cpu-093-identify-linux-cpu | 22.3 | 13.9 | 14.1 | 9.1 | 2 | 2 | 8 | 10 |
| 5 | cpu-081-die-ihs-heatsink-path | 22.1 | 12.0 | 12.2 | 9.6 | 2 | 2 | 19 | 15 |
| 6 | cpu-085-aio-liquid-loop | 22.1 | 11.7 | 11.8 | 9.6 | 2 | 2 | 11 | 13 |
| 7 | cpu-059-snapdragon-soc-mobile | 21.8 | 12.0 | 12.1 | 9.6 | 2 | 2 | 16 | 15 |
| 8 | cpu-056-extensions-vectorielles | 21.5 | 11.6 | 11.7 | 9.7 | 2 | 2 | 8 | 11 |
| 9 | cpu-044-topologie-coeurs-clusters | 21.3 | 11.8 | 12.0 | 9.3 | 2 | 2 | 31 | 23 |
| 10 | cpu-050-numa-sockets-memoire | 21.3 | 12.0 | 12.2 | 9.1 | 2 | 2 | 21 | 17 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 15.5 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.2 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 4.7 dans le top 10, 4.8 sur les cent.
- textes : moyenne 4.0 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 15.4 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.13, filtres r=0.15, flou r=0.15, degrades r=0.05, keyframes r=-0.23, chemins r=-0.09, textes r=0.28.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 92 sur 100, total 14.4 ms (rafraîchissement 4.1, enregistrement 4.2, rastérisation 10.0) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 44 sur 100, total 18.4 ms (rafraîchissement 8.3, enregistrement 8.4, rastérisation 9.7) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 1.8 ms, maximal 34.0 ms par hologramme.
- passage 2 → 3 : écart médian 2.5 ms, maximal 33.5 ms par hologramme.
- passage 3 → 4 : écart médian 1.7 ms, maximal 11.4 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 3.4 ms, maximale 35.6 ms (cpu-019-simd-lanes).


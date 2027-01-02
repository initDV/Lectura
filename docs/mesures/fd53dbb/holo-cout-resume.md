# Mesures d’hologramme (chemin d’export réel, N = 2) · commit fd53dbb656b818db7f4116d935c0877b6a72d6ef

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-096-no-post-diagnostic | 37.6 | 24.2 | 24.6 | 13.2 | 2 | 2 | 12 | 15 |
| 2 | cpu-039-mesi-coherence | 37.2 | 23.0 | 23.4 | 13.8 | 2 | 2 | 32 | 34 |
| 3 | cpu-032-l1-data-cache | 35.6 | 21.9 | 22.2 | 13.3 | 2 | 2 | 21 | 20 |
| 4 | cpu-093-identify-linux-cpu | 35.2 | 24.4 | 24.8 | 10.8 | 2 | 2 | 8 | 10 |
| 5 | cpu-073-turbo-boost | 34.5 | 20.9 | 21.4 | 12.0 | 2 | 2 | 15 | 15 |
| 6 | cpu-095-cpu-100-percent | 34.5 | 21.1 | 21.6 | 13.7 | 2 | 2 | 14 | 12 |
| 7 | cpu-084-case-airflow-noise | 34.5 | 22.9 | 23.6 | 11.1 | 2 | 2 | 10 | 10 |
| 8 | cpu-097-bent-pins-socket-damage | 34.4 | 17.5 | 17.9 | 16.5 | 2 | 2 | 13 | 18 |
| 9 | cpu-063-pcie-cpu-lanes | 34.0 | 18.9 | 19.3 | 13.0 | 2 | 2 | 11 | 13 |
| 10 | cpu-089-undervolting-stability | 33.9 | 15.3 | 16.0 | 17.8 | 2 | 2 | 8 | 9 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 14.4 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.6 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 2.7 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.7 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 15.6 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.09, filtres r=0.23, flou r=0.23, degrades r=-0.02, keyframes r=-0.19, chemins r=-0.28, textes r=0.23.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 99 sur 100, total 19.0 ms (rafraîchissement 6.6, enregistrement 7.0, rastérisation 13.0) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 78 sur 100, total 25.2 ms (rafraîchissement 12.7, enregistrement 13.0, rastérisation 12.9) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 2.7 ms, maximal 45.7 ms par hologramme.
- passage 2 → 3 : écart médian 2.9 ms, maximal 38.0 ms par hologramme.
- passage 3 → 4 : écart médian 2.5 ms, maximal 31.7 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 4.8 ms, maximale 38.0 ms (cpu-053-arm-aarch64).


# Mesures d’hologramme (chemin d’export réel, N = 2) · commit e3191b8595c186acc8841142e37d2e5ef57dbf2a

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-067-nvme-dma | 37.4 | 23.8 | 24.1 | 11.6 | 2 | 2 | 11 | 12 |
| 2 | cpu-093-identify-linux-cpu | 36.0 | 24.4 | 24.8 | 9.9 | 2 | 2 | 8 | 10 |
| 3 | cpu-052-modes-x86 | 34.8 | 16.0 | 16.3 | 20.8 | 2 | 2 | 27 | 21 |
| 4 | cpu-039-mesi-coherence | 34.2 | 21.1 | 21.4 | 11.6 | 2 | 2 | 32 | 34 |
| 5 | cpu-084-case-airflow-noise | 33.3 | 21.9 | 22.2 | 11.9 | 2 | 2 | 10 | 10 |
| 6 | cpu-032-l1-data-cache | 33.1 | 19.8 | 20.1 | 10.3 | 2 | 2 | 21 | 20 |
| 7 | cpu-095-cpu-100-percent | 33.1 | 21.2 | 21.4 | 12.4 | 2 | 2 | 14 | 12 |
| 8 | cpu-085-aio-liquid-loop | 32.2 | 20.3 | 20.6 | 11.3 | 2 | 2 | 11 | 13 |
| 9 | cpu-037-ensembles-voies-tags | 31.9 | 19.2 | 19.6 | 12.4 | 2 | 2 | 8 | 10 |
| 10 | cpu-059-snapdragon-soc-mobile | 31.7 | 18.0 | 18.3 | 13.4 | 2 | 2 | 16 | 15 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 15.8 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.4 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 3.5 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.8 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 15.7 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.07, filtres r=0.19, flou r=0.19, degrades r=-0.01, keyframes r=-0.22, chemins r=-0.17, textes r=0.23.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 98 sur 100, total 18.4 ms (rafraîchissement 6.1, enregistrement 6.4, rastérisation 12.0) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 66 sur 100, total 24.5 ms (rafraîchissement 12.8, enregistrement 13.1, rastérisation 11.7) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 2.3 ms, maximal 44.4 ms par hologramme.
- passage 2 → 3 : écart médian 2.0 ms, maximal 31.1 ms par hologramme.
- passage 3 → 4 : écart médian 2.3 ms, maximal 31.8 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 4.0 ms, maximale 31.8 ms (cpu-002-package-isometrique).


# Mesures d’hologramme (chemin d’export réel, N = 2) · commit f5f3110ecb97b8de11bb73ca41bbec19fb6a3be5

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-014-unite-controle | 41.3 | 21.2 | 21.4 | 19.8 | 2 | 2 | 19 | 17 |
| 2 | cpu-093-identify-linux-cpu | 36.2 | 24.2 | 24.4 | 11.7 | 2 | 2 | 8 | 10 |
| 3 | cpu-067-nvme-dma | 33.9 | 20.0 | 20.2 | 13.7 | 2 | 2 | 11 | 12 |
| 4 | cpu-070-reset-vector-post | 33.6 | 17.1 | 17.2 | 14.9 | 2 | 2 | 11 | 11 |
| 5 | cpu-084-case-airflow-noise | 33.4 | 19.2 | 19.4 | 14.4 | 2 | 2 | 10 | 10 |
| 6 | cpu-046-affinite-cpu-cpuset | 33.2 | 17.8 | 18.0 | 16.2 | 2 | 2 | 22 | 17 |
| 7 | cpu-065-cpu-chipset-link | 32.3 | 17.6 | 17.8 | 15.1 | 2 | 2 | 9 | 9 |
| 8 | cpu-032-l1-data-cache | 32.2 | 18.3 | 18.5 | 13.7 | 2 | 2 | 21 | 20 |
| 9 | cpu-015-registres-generaux | 31.7 | 16.9 | 17.1 | 14.8 | 2 | 2 | 20 | 24 |
| 10 | cpu-044-topologie-coeurs-clusters | 31.7 | 20.7 | 20.9 | 14.2 | 2 | 2 | 31 | 23 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 16.2 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.2 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 4.3 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.9 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 15.3 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.00, filtres r=0.15, flou r=0.15, degrades r=-0.02, keyframes r=-0.35, chemins r=-0.17, textes r=0.30.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 93 sur 100, total 21.1 ms (rafraîchissement 5.3, enregistrement 5.5, rastérisation 15.1) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 51 sur 100, total 27.2 ms (rafraîchissement 11.9, enregistrement 12.1, rastérisation 15.1) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 3.8 ms, maximal 26.7 ms par hologramme.
- passage 2 → 3 : écart médian 2.5 ms, maximal 24.3 ms par hologramme.
- passage 3 → 4 : écart médian 2.1 ms, maximal 37.1 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 5.0 ms, maximale 37.1 ms (cpu-044-topologie-coeurs-clusters).


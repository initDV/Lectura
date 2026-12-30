# Mesures d’hologramme (chemin d’export réel, N = 2) · commit f70253647f0eec6fcbe1046d496773187798e24c

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-084-case-airflow-noise | 36.2 | 22.0 | 22.1 | 13.7 | 2 | 2 | 10 | 10 |
| 2 | cpu-044-topologie-coeurs-clusters | 35.5 | 22.2 | 22.4 | 12.2 | 2 | 2 | 31 | 23 |
| 3 | cpu-064-memory-channels | 34.4 | 18.9 | 19.1 | 14.1 | 2 | 2 | 17 | 19 |
| 4 | cpu-093-identify-linux-cpu | 33.4 | 22.5 | 22.7 | 13.1 | 2 | 2 | 8 | 10 |
| 5 | cpu-067-nvme-dma | 33.1 | 20.2 | 20.4 | 12.7 | 2 | 2 | 11 | 12 |
| 6 | cpu-081-die-ihs-heatsink-path | 33.1 | 19.8 | 20.0 | 12.7 | 2 | 2 | 19 | 15 |
| 7 | cpu-070-reset-vector-post | 32.5 | 18.0 | 18.2 | 13.2 | 2 | 2 | 11 | 11 |
| 8 | cpu-100-classical-quantum-processor | 32.3 | 19.1 | 19.2 | 13.3 | 2 | 2 | 14 | 14 |
| 9 | cpu-056-extensions-vectorielles | 31.8 | 16.3 | 16.5 | 15.3 | 2 | 2 | 8 | 11 |
| 10 | cpu-078-resource-bottleneck | 31.6 | 17.9 | 18.0 | 13.4 | 2 | 2 | 12 | 13 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 14.1 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.2 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 1.9 dans le top 10, 4.8 sur les cent.
- textes : moyenne 4.0 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 13.8 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.04, filtres r=0.15, flou r=0.15, degrades r=-0.01, keyframes r=-0.16, chemins r=-0.24, textes r=0.19.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 95 sur 100, total 19.6 ms (rafraîchissement 5.3, enregistrement 5.4, rastérisation 14.8) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 38 sur 100, total 27.2 ms (rafraîchissement 13.0, enregistrement 13.2, rastérisation 14.0) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 2.7 ms, maximal 20.9 ms par hologramme.
- passage 2 → 3 : écart médian 2.9 ms, maximal 30.4 ms par hologramme.
- passage 3 → 4 : écart médian 2.6 ms, maximal 29.4 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 4.8 ms, maximale 31.7 ms (cpu-095-cpu-100-percent).


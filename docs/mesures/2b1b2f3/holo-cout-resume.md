# Mesures d’hologramme (chemin d’export réel, N = 2) · commit 2b1b2f3b74e279c969c353868aa442168ad121ee

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-032-l1-data-cache | 35.4 | 23.0 | 23.1 | 3.6 | 2 | 2 | 21 | 20 |
| 2 | cpu-002-package-isometrique | 29.7 | 16.0 | 16.2 | 13.5 | 2 | 2 | 13 | 12 |
| 3 | cpu-067-nvme-dma | 28.6 | 15.6 | 15.8 | 12.0 | 2 | 2 | 11 | 12 |
| 4 | cpu-093-identify-linux-cpu | 28.4 | 19.2 | 19.4 | 9.4 | 2 | 2 | 8 | 10 |
| 5 | cpu-066-integrated-discrete-gpu | 28.2 | 16.5 | 16.7 | 11.8 | 2 | 2 | 11 | 11 |
| 6 | cpu-072-frequency-ghz | 28.1 | 13.8 | 14.0 | 9.0 | 2 | 2 | 8 | 10 |
| 7 | cpu-015-registres-generaux | 27.8 | 14.5 | 14.6 | 12.0 | 2 | 2 | 20 | 24 |
| 8 | cpu-063-pcie-cpu-lanes | 27.4 | 16.6 | 16.8 | 11.8 | 2 | 2 | 11 | 13 |
| 9 | cpu-070-reset-vector-post | 27.3 | 15.3 | 15.4 | 11.7 | 2 | 2 | 11 | 11 |
| 10 | cpu-095-cpu-100-percent | 26.5 | 16.6 | 16.8 | 10.6 | 2 | 2 | 14 | 12 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 12.8 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.4 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 1.5 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.8 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 13.5 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.08, filtres r=0.21, flou r=0.21, degrades r=-0.01, keyframes r=-0.04, chemins r=-0.18, textes r=-0.02.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 100 sur 100, total 15.8 ms (rafraîchissement 4.5, enregistrement 4.7, rastérisation 9.2) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 74 sur 100, total 20.5 ms (rafraîchissement 8.9, enregistrement 9.0, rastérisation 11.3) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 2.4 ms, maximal 12.7 ms par hologramme.
- passage 2 → 3 : écart médian 2.2 ms, maximal 16.9 ms par hologramme.
- passage 3 → 4 : écart médian 2.6 ms, maximal 28.5 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 4.1 ms, maximale 34.4 ms (cpu-001-system-overview).


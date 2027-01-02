# Mesures d’hologramme (chemin d’export réel, N = 2) · commit 65f5eb5e017136f956aa446eca6e36672432ce3c

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-093-identify-linux-cpu | 30.3 | 17.8 | 18.0 | 12.3 | 2 | 2 | 8 | 10 |
| 2 | cpu-032-l1-data-cache | 27.8 | 15.1 | 15.4 | 9.5 | 2 | 2 | 21 | 20 |
| 3 | cpu-037-ensembles-voies-tags | 27.3 | 16.0 | 16.3 | 11.3 | 2 | 2 | 8 | 10 |
| 4 | cpu-100-classical-quantum-processor | 27.3 | 12.6 | 12.8 | 14.4 | 2 | 2 | 14 | 14 |
| 5 | cpu-015-registres-generaux | 26.8 | 13.9 | 14.2 | 12.7 | 2 | 2 | 20 | 24 |
| 6 | cpu-073-turbo-boost | 26.8 | 13.6 | 13.8 | 12.5 | 2 | 2 | 15 | 15 |
| 7 | cpu-064-memory-channels | 26.7 | 13.8 | 14.0 | 12.8 | 2 | 2 | 17 | 19 |
| 8 | cpu-090-install-remove-socket | 26.7 | 12.5 | 12.8 | 11.4 | 2 | 2 | 10 | 14 |
| 9 | cpu-061-bus-address-data-control | 26.7 | 12.0 | 12.2 | 14.3 | 2 | 2 | 9 | 12 |
| 10 | cpu-078-resource-bottleneck | 26.6 | 14.4 | 14.6 | 12.0 | 2 | 2 | 12 | 13 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 13.4 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.6 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 3.0 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.7 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 15.1 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=-0.05, filtres r=0.16, flou r=0.16, degrades r=-0.12, keyframes r=-0.12, chemins r=-0.33, textes r=0.15.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 95 sur 100, total 18.4 ms (rafraîchissement 4.3, enregistrement 4.5, rastérisation 13.9) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 55 sur 100, total 22.7 ms (rafraîchissement 9.2, enregistrement 9.4, rastérisation 13.2) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 2.0 ms, maximal 12.4 ms par hologramme.
- passage 2 → 3 : écart médian 1.7 ms, maximal 57.3 ms par hologramme.
- passage 3 → 4 : écart médian 1.7 ms, maximal 54.3 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 3.4 ms, maximale 57.3 ms (cpu-067-nvme-dma).


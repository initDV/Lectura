# Mesures d’hologramme (chemin d’export réel, N = 2) · commit 76f55f47dfee74e01755ae3bec01c63baafbe5c4

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-093-identify-linux-cpu | 29.4 | 17.4 | 17.5 | 11.9 | 2 | 2 | 8 | 10 |
| 2 | cpu-073-turbo-boost | 28.2 | 13.3 | 13.5 | 14.3 | 2 | 2 | 15 | 15 |
| 3 | cpu-042-smt-threads | 27.2 | 12.3 | 12.5 | 13.4 | 2 | 2 | 17 | 21 |
| 4 | cpu-037-ensembles-voies-tags | 27.1 | 14.0 | 14.1 | 13.0 | 2 | 2 | 8 | 10 |
| 5 | cpu-039-mesi-coherence | 26.4 | 12.8 | 12.9 | 13.4 | 2 | 2 | 32 | 34 |
| 6 | cpu-100-classical-quantum-processor | 25.9 | 13.5 | 13.6 | 12.6 | 2 | 2 | 14 | 14 |
| 7 | cpu-067-nvme-dma | 25.6 | 15.1 | 15.3 | 9.8 | 2 | 2 | 11 | 12 |
| 8 | cpu-032-l1-data-cache | 25.5 | 13.5 | 13.7 | 12.7 | 2 | 2 | 21 | 20 |
| 9 | cpu-061-bus-address-data-control | 25.5 | 12.8 | 12.9 | 12.9 | 2 | 2 | 9 | 12 |
| 10 | cpu-095-cpu-100-percent | 25.5 | 14.6 | 14.7 | 10.5 | 2 | 2 | 14 | 12 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 14.9 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.8 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 3.5 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.6 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 16.0 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.03, filtres r=0.19, flou r=0.19, degrades r=-0.08, keyframes r=-0.16, chemins r=-0.19, textes r=0.20.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 97 sur 100, total 16.8 ms (rafraîchissement 4.3, enregistrement 4.5, rastérisation 12.3) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 45 sur 100, total 22.6 ms (rafraîchissement 8.7, enregistrement 8.9, rastérisation 13.9) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 1.8 ms, maximal 18.5 ms par hologramme.
- passage 2 → 3 : écart médian 2.2 ms, maximal 27.2 ms par hologramme.
- passage 3 → 4 : écart médian 1.8 ms, maximal 26.5 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 3.1 ms, maximale 27.2 ms (cpu-070-reset-vector-post).


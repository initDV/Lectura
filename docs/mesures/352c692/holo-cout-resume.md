# Mesures d’hologramme (chemin d’export réel, N = 2) · commit 352c692ee1b7175bd209a733ab139a65c89b01d2

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-093-identify-linux-cpu | 30.0 | 18.9 | 19.3 | 10.9 | 2 | 2 | 8 | 10 |
| 2 | cpu-095-cpu-100-percent | 29.5 | 16.5 | 16.8 | 12.1 | 2 | 2 | 14 | 12 |
| 3 | cpu-100-classical-quantum-processor | 28.9 | 15.5 | 15.7 | 14.2 | 2 | 2 | 14 | 14 |
| 4 | cpu-032-l1-data-cache | 28.5 | 15.8 | 16.0 | 12.5 | 2 | 2 | 21 | 20 |
| 5 | cpu-081-die-ihs-heatsink-path | 27.6 | 14.0 | 14.2 | 13.4 | 2 | 2 | 19 | 15 |
| 6 | cpu-039-mesi-coherence | 27.2 | 13.8 | 14.1 | 13.3 | 2 | 2 | 32 | 34 |
| 7 | cpu-067-nvme-dma | 27.2 | 14.9 | 15.1 | 11.9 | 2 | 2 | 11 | 12 |
| 8 | cpu-064-memory-channels | 26.7 | 12.8 | 13.1 | 13.6 | 2 | 2 | 17 | 19 |
| 9 | cpu-073-turbo-boost | 26.7 | 13.4 | 13.7 | 12.2 | 2 | 2 | 15 | 15 |
| 10 | cpu-037-ensembles-voies-tags | 26.6 | 14.3 | 14.6 | 12.1 | 2 | 2 | 8 | 10 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 15.9 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.8 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 3.5 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.7 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 16.1 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.05, filtres r=0.23, flou r=0.23, degrades r=-0.07, keyframes r=-0.23, chemins r=-0.20, textes r=0.25.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 100 sur 100, total 15.1 ms (rafraîchissement 4.4, enregistrement 4.7, rastérisation 10.4) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 59 sur 100, total 21.9 ms (rafraîchissement 8.5, enregistrement 9.0, rastérisation 13.3) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 2.1 ms, maximal 19.3 ms par hologramme.
- passage 2 → 3 : écart médian 1.6 ms, maximal 10.9 ms par hologramme.
- passage 3 → 4 : écart médian 1.8 ms, maximal 11.5 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 3.4 ms, maximale 16.4 ms (cpu-081-die-ihs-heatsink-path).


# Mesures d’hologramme (chemin d’export réel, N = 2) · commit b2c70a91762ce15a311a0be67238a969bd7f4f6f

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-042-smt-threads | 25.0 | 15.0 | 15.4 | 7.3 | 2 | 2 | 17 | 21 |
| 2 | cpu-067-nvme-dma | 23.0 | 13.2 | 13.4 | 9.6 | 2 | 2 | 11 | 12 |
| 3 | cpu-037-ensembles-voies-tags | 22.8 | 11.4 | 11.5 | 10.5 | 2 | 2 | 8 | 10 |
| 4 | cpu-093-identify-linux-cpu | 22.8 | 14.0 | 14.2 | 8.8 | 2 | 2 | 8 | 10 |
| 5 | cpu-032-l1-data-cache | 22.7 | 12.8 | 12.9 | 8.6 | 2 | 2 | 21 | 20 |
| 6 | cpu-070-reset-vector-post | 21.4 | 11.5 | 11.7 | 9.1 | 2 | 2 | 11 | 11 |
| 7 | cpu-074-ipc | 21.4 | 11.2 | 11.3 | 9.5 | 2 | 2 | 7 | 8 |
| 8 | cpu-095-cpu-100-percent | 21.3 | 12.1 | 12.2 | 9.4 | 2 | 2 | 14 | 12 |
| 9 | cpu-085-aio-liquid-loop | 21.1 | 11.4 | 11.5 | 9.5 | 2 | 2 | 11 | 13 |
| 10 | cpu-039-mesi-coherence | 21.0 | 11.9 | 12.0 | 8.4 | 2 | 2 | 32 | 34 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 14.0 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.6 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 2.7 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.7 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 15.1 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=-0.01, filtres r=0.24, flou r=0.24, degrades r=-0.12, keyframes r=-0.17, chemins r=-0.22, textes r=0.10.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 100 sur 100, total 11.1 ms (rafraîchissement 3.9, enregistrement 4.0, rastérisation 8.0) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 85 sur 100, total 14.8 ms (rafraîchissement 6.6, enregistrement 6.7, rastérisation 8.1) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 2.0 ms, maximal 20.5 ms par hologramme.
- passage 2 → 3 : écart médian 1.9 ms, maximal 11.9 ms par hologramme.
- passage 3 → 4 : écart médian 1.7 ms, maximal 24.5 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 2.9 ms, maximale 24.5 ms (cpu-011-cmos-porte-logique).


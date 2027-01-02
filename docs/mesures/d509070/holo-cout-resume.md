# Mesures d’hologramme (chemin d’export réel, N = 2) · commit d509070aa5b64faa92fb57f7e42fce90c161426e

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-001-system-overview | 22.0 | 11.3 | 12.1 | 10.8 | 2 | 2 | 22 | 28 |
| 2 | cpu-032-l1-data-cache | 21.8 | 12.9 | 13.0 | 7.2 | 2 | 2 | 21 | 20 |
| 3 | cpu-067-nvme-dma | 21.4 | 12.7 | 12.8 | 8.6 | 2 | 2 | 11 | 12 |
| 4 | cpu-093-identify-linux-cpu | 21.2 | 13.3 | 13.4 | 7.8 | 2 | 2 | 8 | 10 |
| 5 | cpu-058-apple-silicon-soc | 20.2 | 11.3 | 11.4 | 9.1 | 2 | 2 | 27 | 22 |
| 6 | cpu-052-modes-x86 | 19.8 | 10.9 | 11.0 | 8.8 | 2 | 2 | 27 | 21 |
| 7 | cpu-054-riscv-base-extensions | 19.8 | 10.6 | 10.7 | 9.0 | 2 | 2 | 14 | 14 |
| 8 | cpu-095-cpu-100-percent | 19.3 | 11.2 | 11.3 | 8.0 | 2 | 2 | 14 | 12 |
| 9 | cpu-063-pcie-cpu-lanes | 19.1 | 10.5 | 10.6 | 8.5 | 2 | 2 | 11 | 13 |
| 10 | cpu-066-integrated-discrete-gpu | 19.1 | 10.4 | 10.5 | 8.4 | 2 | 2 | 11 | 11 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 16.6 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.4 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 4.6 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.7 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 16.3 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.19, filtres r=0.16, flou r=0.16, degrades r=0.04, keyframes r=-0.19, chemins r=-0.05, textes r=0.12.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 96 sur 100, total 11.9 ms (rafraîchissement 3.5, enregistrement 3.6, rastérisation 8.6) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 76 sur 100, total 14.5 ms (rafraîchissement 6.4, enregistrement 6.5, rastérisation 8.0) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 1.6 ms, maximal 12.1 ms par hologramme.
- passage 2 → 3 : écart médian 1.7 ms, maximal 12.3 ms par hologramme.
- passage 3 → 4 : écart médian 1.8 ms, maximal 17.4 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 2.8 ms, maximale 17.4 ms (cpu-052-modes-x86).


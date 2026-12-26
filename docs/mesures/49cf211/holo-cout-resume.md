# Mesures d’hologramme (chemin d’export réel, N = 2) · commit 49cf211c5aaed309bd8bd61b06e960ad8dcf5d9e

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-001-system-overview | 61.0 | 56.4 | 58.2 | 2.7 | 2 | 2 | 22 | 28 |
| 2 | cpu-039-mesi-coherence | 33.1 | 21.1 | 21.2 | 11.8 | 2 | 2 | 32 | 34 |
| 3 | cpu-032-l1-data-cache | 33.1 | 21.3 | 21.5 | 11.6 | 2 | 2 | 21 | 20 |
| 4 | cpu-067-nvme-dma | 32.4 | 20.3 | 20.7 | 12.8 | 2 | 2 | 11 | 12 |
| 5 | cpu-097-bent-pins-socket-damage | 31.9 | 20.5 | 20.7 | 11.2 | 2 | 2 | 13 | 18 |
| 6 | cpu-029-branch-prediction | 31.9 | 18.1 | 18.2 | 9.6 | 2 | 2 | 14 | 19 |
| 7 | cpu-063-pcie-cpu-lanes | 31.6 | 18.6 | 18.8 | 12.8 | 2 | 2 | 11 | 13 |
| 8 | cpu-093-identify-linux-cpu | 31.4 | 21.7 | 21.8 | 10.9 | 2 | 2 | 8 | 10 |
| 9 | cpu-037-ensembles-voies-tags | 30.6 | 18.0 | 18.2 | 12.4 | 2 | 2 | 8 | 10 |
| 10 | cpu-095-cpu-100-percent | 30.5 | 19.9 | 20.0 | 10.5 | 2 | 2 | 14 | 12 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 15.4 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.8 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 4.9 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.6 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 17.6 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.29, filtres r=0.17, flou r=0.17, degrades r=0.07, keyframes r=-0.03, chemins r=0.06, textes r=0.04.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 96 sur 100, total 16.5 ms (rafraîchissement 5.2, enregistrement 5.4, rastérisation 11.9) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 52 sur 100, total 24.9 ms (rafraîchissement 12.2, enregistrement 12.4, rastérisation 12.9) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 3.0 ms, maximal 24.4 ms par hologramme.
- passage 2 → 3 : écart médian 2.3 ms, maximal 20.2 ms par hologramme.
- passage 3 → 4 : écart médian 2.5 ms, maximal 31.7 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 4.0 ms, maximale 31.7 ms (cpu-001-system-overview).


# Mesures d’hologramme (chemin d’export réel, N = 2) · commit 83f121391dd20615164609272ce87b53e8aab5cf

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-001-system-overview | 36.5 | 30.9 | 31.2 | 5.3 | 2 | 2 | 22 | 28 |
| 2 | cpu-067-nvme-dma | 34.1 | 23.0 | 23.1 | 10.9 | 2 | 2 | 11 | 12 |
| 3 | cpu-075-latency-throughput | 33.8 | 21.7 | 21.9 | 11.4 | 2 | 2 | 15 | 10 |
| 4 | cpu-096-no-post-diagnostic | 31.9 | 19.8 | 20.0 | 10.8 | 2 | 2 | 12 | 15 |
| 5 | cpu-024-cycle-instruction | 31.7 | 18.5 | 18.7 | 11.9 | 2 | 2 | 27 | 18 |
| 6 | cpu-078-resource-bottleneck | 31.6 | 18.3 | 18.5 | 13.2 | 2 | 2 | 12 | 13 |
| 7 | cpu-093-identify-linux-cpu | 31.6 | 22.4 | 22.6 | 9.3 | 2 | 2 | 8 | 10 |
| 8 | cpu-098-spectre-speculative-execution | 31.5 | 20.1 | 20.3 | 11.2 | 2 | 2 | 9 | 14 |
| 9 | cpu-032-l1-data-cache | 31.5 | 17.0 | 17.1 | 12.2 | 2 | 2 | 21 | 20 |
| 10 | cpu-090-install-remove-socket | 31.2 | 19.2 | 19.4 | 11.8 | 2 | 2 | 10 | 14 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 14.7 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.7 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 3.4 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.8 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 15.4 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.16, filtres r=0.18, flou r=0.18, degrades r=0.04, keyframes r=-0.05, chemins r=-0.15, textes r=0.08.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 99 sur 100, total 18.5 ms (rafraîchissement 7.6, enregistrement 7.8, rastérisation 10.7) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 63 sur 100, total 23.7 ms (rafraîchissement 12.1, enregistrement 12.4, rastérisation 11.3) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 3.4 ms, maximal 39.3 ms par hologramme.
- passage 2 → 3 : écart médian 2.7 ms, maximal 49.3 ms par hologramme.
- passage 3 → 4 : écart médian 2.9 ms, maximal 29.5 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 5.2 ms, maximale 49.3 ms (cpu-001-system-overview).


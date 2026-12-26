# Mesures d’hologramme (chemin d’export réel, N = 2) · commit 46abebef2136782da79eb9f7175d4e509fc7ac35

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-066-integrated-discrete-gpu | 34.2 | 18.4 | 18.6 | 10.6 | 2 | 2 | 11 | 11 |
| 2 | cpu-093-identify-linux-cpu | 31.6 | 21.2 | 21.6 | 9.8 | 2 | 2 | 8 | 10 |
| 3 | cpu-067-nvme-dma | 29.9 | 18.5 | 18.7 | 11.6 | 2 | 2 | 11 | 12 |
| 4 | cpu-032-l1-data-cache | 29.5 | 18.1 | 18.3 | 7.4 | 2 | 2 | 21 | 20 |
| 5 | cpu-069-vrm-eps-power | 28.8 | 17.4 | 17.7 | 10.5 | 2 | 2 | 12 | 12 |
| 6 | cpu-042-smt-threads | 28.0 | 16.3 | 16.7 | 11.2 | 2 | 2 | 17 | 21 |
| 7 | cpu-078-resource-bottleneck | 27.9 | 16.3 | 16.6 | 10.8 | 2 | 2 | 12 | 13 |
| 8 | cpu-075-latency-throughput | 27.7 | 16.5 | 16.8 | 10.9 | 2 | 2 | 15 | 10 |
| 9 | cpu-100-classical-quantum-processor | 27.5 | 15.6 | 15.8 | 11.2 | 2 | 2 | 14 | 14 |
| 10 | cpu-096-no-post-diagnostic | 26.8 | 15.3 | 15.6 | 11.2 | 2 | 2 | 12 | 15 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 13.3 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.4 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 1.6 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.8 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 13.8 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.04, filtres r=0.17, flou r=0.17, degrades r=-0.05, keyframes r=-0.22, chemins r=-0.21, textes r=0.21.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 93 sur 100, total 17.3 ms (rafraîchissement 5.5, enregistrement 5.8, rastérisation 11.5) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 69 sur 100, total 21.3 ms (rafraîchissement 9.7, enregistrement 10.0, rastérisation 11.1) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 1.7 ms, maximal 9.5 ms par hologramme.
- passage 2 → 3 : écart médian 1.7 ms, maximal 17.9 ms par hologramme.
- passage 3 → 4 : écart médian 1.9 ms, maximal 32.1 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 2.9 ms, maximale 32.1 ms (cpu-003-substrat-interposeur).


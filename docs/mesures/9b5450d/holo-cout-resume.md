# Mesures d’hologramme (chemin d’export réel, N = 2) · commit 9b5450d6646d74fb046040e311ac719dd528dba7

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-093-identify-linux-cpu | 32.7 | 21.6 | 21.8 | 10.9 | 2 | 2 | 8 | 10 |
| 2 | cpu-039-mesi-coherence | 32.1 | 20.1 | 20.3 | 11.9 | 2 | 2 | 32 | 34 |
| 3 | cpu-067-nvme-dma | 31.9 | 20.0 | 20.2 | 11.7 | 2 | 2 | 11 | 12 |
| 4 | cpu-001-system-overview | 31.8 | 18.7 | 19.9 | 11.9 | 2 | 2 | 22 | 28 |
| 5 | cpu-096-no-post-diagnostic | 31.6 | 17.1 | 17.3 | 10.8 | 2 | 2 | 12 | 15 |
| 6 | cpu-044-topologie-coeurs-clusters | 31.3 | 19.7 | 19.9 | 11.8 | 2 | 2 | 31 | 23 |
| 7 | cpu-070-reset-vector-post | 31.2 | 19.8 | 20.0 | 11.3 | 2 | 2 | 11 | 11 |
| 8 | cpu-075-latency-throughput | 30.9 | 19.2 | 19.4 | 12.0 | 2 | 2 | 15 | 10 |
| 9 | cpu-032-l1-data-cache | 30.5 | 19.0 | 19.2 | 11.3 | 2 | 2 | 21 | 20 |
| 10 | cpu-095-cpu-100-percent | 29.3 | 17.9 | 18.0 | 11.3 | 2 | 2 | 14 | 12 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 17.7 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.6 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 5.1 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.7 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 17.5 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.21, filtres r=0.19, flou r=0.19, degrades r=0.11, keyframes r=-0.05, chemins r=-0.12, textes r=0.08.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 98 sur 100, total 17.6 ms (rafraîchissement 5.2, enregistrement 5.4, rastérisation 12.2) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 86 sur 100, total 20.3 ms (rafraîchissement 9.2, enregistrement 9.3, rastérisation 9.8) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 2.9 ms, maximal 29.9 ms par hologramme.
- passage 2 → 3 : écart médian 3.2 ms, maximal 29.9 ms par hologramme.
- passage 3 → 4 : écart médian 2.7 ms, maximal 30.9 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 4.8 ms, maximale 30.9 ms (cpu-003-substrat-interposeur).


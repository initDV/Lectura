# Mesures d’hologramme (chemin d’export réel, N = 2) · commit 4195b57308a2fa70989689056314f2ed551ae851

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-066-integrated-discrete-gpu | 47.8 | 34.3 | 34.5 | 12.0 | 2 | 2 | 11 | 11 |
| 2 | cpu-039-mesi-coherence | 35.0 | 21.2 | 21.3 | 12.0 | 2 | 2 | 32 | 34 |
| 3 | cpu-032-l1-data-cache | 34.4 | 22.5 | 22.6 | 11.8 | 2 | 2 | 21 | 20 |
| 4 | cpu-046-affinite-cpu-cpuset | 33.3 | 19.9 | 20.1 | 13.5 | 2 | 2 | 22 | 17 |
| 5 | cpu-093-identify-linux-cpu | 33.0 | 23.5 | 23.7 | 10.7 | 2 | 2 | 8 | 10 |
| 6 | cpu-085-aio-liquid-loop | 31.7 | 18.3 | 18.5 | 11.5 | 2 | 2 | 11 | 13 |
| 7 | cpu-084-case-airflow-noise | 31.5 | 20.6 | 20.8 | 11.5 | 2 | 2 | 10 | 10 |
| 8 | cpu-100-classical-quantum-processor | 31.5 | 19.2 | 19.4 | 11.9 | 2 | 2 | 14 | 14 |
| 9 | cpu-098-spectre-speculative-execution | 31.4 | 18.9 | 19.1 | 12.0 | 2 | 2 | 9 | 14 |
| 10 | cpu-024-cycle-instruction | 31.1 | 18.4 | 18.7 | 12.1 | 2 | 2 | 27 | 18 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 16.5 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.7 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 3.2 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.8 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 16.1 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.12, filtres r=0.20, flou r=0.20, degrades r=0.12, keyframes r=-0.14, chemins r=-0.13, textes r=0.19.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 100 sur 100, total 16.6 ms (rafraîchissement 5.0, enregistrement 5.1, rastérisation 11.7) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 73 sur 100, total 22.8 ms (rafraîchissement 11.4, enregistrement 11.6, rastérisation 10.9) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 2.7 ms, maximal 28.3 ms par hologramme.
- passage 2 → 3 : écart médian 3.3 ms, maximal 21.9 ms par hologramme.
- passage 3 → 4 : écart médian 2.3 ms, maximal 16.8 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 4.8 ms, maximale 21.9 ms (cpu-066-integrated-discrete-gpu).


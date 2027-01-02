# Mesures d’hologramme (chemin d’export réel, N = 2) · commit e31b097e81a244af944839ea5da8ac099581a2cb

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-052-modes-x86 | 24.9 | 11.3 | 11.4 | 10.2 | 2 | 2 | 27 | 21 |
| 2 | cpu-046-affinite-cpu-cpuset | 24.8 | 14.2 | 14.3 | 1.7 | 2 | 2 | 22 | 17 |
| 3 | cpu-058-apple-silicon-soc | 24.1 | 12.9 | 13.1 | 9.8 | 2 | 2 | 27 | 22 |
| 4 | cpu-029-branch-prediction | 24.0 | 10.6 | 10.8 | 10.3 | 2 | 2 | 14 | 19 |
| 5 | cpu-084-case-airflow-noise | 23.9 | 13.9 | 14.0 | 9.8 | 2 | 2 | 10 | 10 |
| 6 | cpu-001-system-overview | 23.8 | 12.8 | 13.5 | 10.3 | 2 | 2 | 22 | 28 |
| 7 | cpu-075-latency-throughput | 23.7 | 14.1 | 14.2 | 9.5 | 2 | 2 | 15 | 10 |
| 8 | cpu-044-topologie-coeurs-clusters | 23.1 | 11.9 | 12.1 | 10.8 | 2 | 2 | 31 | 23 |
| 9 | cpu-064-memory-channels | 23.0 | 13.9 | 14.0 | 9.8 | 2 | 2 | 17 | 19 |
| 10 | cpu-004-monolithique-chiplets | 22.8 | 8.5 | 8.6 | 10.7 | 2 | 2 | 22 | 18 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 20.7 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.8 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 9.1 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.6 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 18.7 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.28, filtres r=0.10, flou r=0.10, degrades r=0.24, keyframes r=-0.06, chemins r=0.09, textes r=0.06.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 86 sur 100, total 16.3 ms (rafraîchissement 4.1, enregistrement 4.2, rastérisation 12.1) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 82 sur 100, total 16.6 ms (rafraîchissement 6.3, enregistrement 6.5, rastérisation 9.5) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 2.7 ms, maximal 12.0 ms par hologramme.
- passage 2 → 3 : écart médian 2.1 ms, maximal 14.7 ms par hologramme.
- passage 3 → 4 : écart médian 1.7 ms, maximal 24.5 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 3.3 ms, maximale 29.3 ms (cpu-088-overclock-stability).


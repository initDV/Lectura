# Mesures d’hologramme (chemin d’export réel, N = 2) · commit a27863e6e1f9640c4cfcc53730de760d6003ee19

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-093-identify-linux-cpu | 37.2 | 27.0 | 27.1 | 12.0 | 2 | 2 | 8 | 10 |
| 2 | cpu-001-system-overview | 33.0 | 20.1 | 20.8 | 11.6 | 2 | 2 | 22 | 28 |
| 3 | cpu-078-resource-bottleneck | 32.1 | 19.5 | 19.7 | 12.1 | 2 | 2 | 12 | 13 |
| 4 | cpu-084-case-airflow-noise | 31.1 | 19.9 | 20.0 | 10.9 | 2 | 2 | 10 | 10 |
| 5 | cpu-098-spectre-speculative-execution | 30.7 | 18.7 | 18.9 | 11.4 | 2 | 2 | 9 | 14 |
| 6 | cpu-039-mesi-coherence | 29.9 | 19.1 | 19.3 | 9.8 | 2 | 2 | 32 | 34 |
| 7 | cpu-095-cpu-100-percent | 29.9 | 18.5 | 18.7 | 11.2 | 2 | 2 | 14 | 12 |
| 8 | cpu-085-aio-liquid-loop | 29.2 | 16.4 | 16.5 | 11.7 | 2 | 2 | 11 | 13 |
| 9 | cpu-077-amdahl-parallel-speedup | 29.1 | 15.8 | 15.9 | 11.2 | 2 | 2 | 6 | 8 |
| 10 | cpu-044-topologie-coeurs-clusters | 29.0 | 16.4 | 16.6 | 11.4 | 2 | 2 | 31 | 23 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 15.5 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.4 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 4.3 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.8 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 16.5 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.04, filtres r=0.21, flou r=0.21, degrades r=-0.05, keyframes r=-0.18, chemins r=-0.22, textes r=0.21.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 99 sur 100, total 16.7 ms (rafraîchissement 4.3, enregistrement 4.4, rastérisation 12.3) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 68 sur 100, total 22.2 ms (rafraîchissement 11.1, enregistrement 11.3, rastérisation 11.0) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 3.3 ms, maximal 21.8 ms par hologramme.
- passage 2 → 3 : écart médian 2.6 ms, maximal 13.0 ms par hologramme.
- passage 3 → 4 : écart médian 3.2 ms, maximal 16.1 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 4.8 ms, maximale 16.1 ms (cpu-012-topologie-package-coeurs).


# Mesures d’hologramme (chemin d’export réel, N = 2) · commit 849a87b6e0203a5f73f97fd9e3d3da778c9cd187

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-093-identify-linux-cpu | 31.1 | 20.3 | 20.5 | 11.3 | 2 | 2 | 8 | 10 |
| 2 | cpu-039-mesi-coherence | 27.7 | 16.4 | 16.8 | 10.3 | 2 | 2 | 32 | 34 |
| 3 | cpu-095-cpu-100-percent | 27.6 | 16.7 | 17.0 | 11.8 | 2 | 2 | 14 | 12 |
| 4 | cpu-032-l1-data-cache | 27.2 | 17.0 | 17.4 | 9.8 | 2 | 2 | 21 | 20 |
| 5 | cpu-063-pcie-cpu-lanes | 27.1 | 16.5 | 16.7 | 10.8 | 2 | 2 | 11 | 13 |
| 6 | cpu-054-riscv-base-extensions | 27.0 | 14.3 | 14.5 | 10.7 | 2 | 2 | 14 | 14 |
| 7 | cpu-084-case-airflow-noise | 26.9 | 14.1 | 14.6 | 12.0 | 2 | 2 | 10 | 10 |
| 8 | cpu-064-memory-channels | 26.8 | 13.9 | 14.2 | 11.1 | 2 | 2 | 17 | 19 |
| 9 | cpu-078-resource-bottleneck | 26.7 | 16.0 | 16.5 | 10.4 | 2 | 2 | 12 | 13 |
| 10 | cpu-037-ensembles-voies-tags | 26.6 | 15.0 | 15.3 | 11.4 | 2 | 2 | 8 | 10 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 14.7 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.6 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 2.7 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.6 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 15.5 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.04, filtres r=0.24, flou r=0.24, degrades r=-0.05, keyframes r=-0.16, chemins r=-0.24, textes r=0.15.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 99 sur 100, total 15.5 ms (rafraîchissement 4.7, enregistrement 5.0, rastérisation 10.1) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 77 sur 100, total 20.3 ms (rafraîchissement 9.7, enregistrement 9.9, rastérisation 10.5) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 1.8 ms, maximal 30.5 ms par hologramme.
- passage 2 → 3 : écart médian 1.5 ms, maximal 16.1 ms par hologramme.
- passage 3 → 4 : écart médian 1.5 ms, maximal 13.3 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 2.8 ms, maximale 16.1 ms (cpu-019-simd-lanes).


# Mesures d’hologramme (chemin d’export réel, N = 2) · commit 7efe788f597350967c53e8534c57daccf64fcc27

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-084-case-airflow-noise | 27.0 | 14.3 | 14.4 | 10.1 | 2 | 2 | 10 | 10 |
| 2 | cpu-093-identify-linux-cpu | 26.7 | 17.7 | 17.8 | 8.6 | 2 | 2 | 8 | 10 |
| 3 | cpu-061-bus-address-data-control | 25.8 | 15.2 | 15.4 | 9.9 | 2 | 2 | 9 | 12 |
| 4 | cpu-075-latency-throughput | 25.7 | 13.8 | 13.9 | 6.9 | 2 | 2 | 15 | 10 |
| 5 | cpu-023-format-instruction-binaire | 25.3 | 11.2 | 11.6 | 13.0 | 2 | 2 | 27 | 17 |
| 6 | cpu-042-smt-threads | 25.0 | 15.4 | 15.6 | 9.3 | 2 | 2 | 17 | 21 |
| 7 | cpu-095-cpu-100-percent | 24.8 | 15.6 | 15.7 | 9.1 | 2 | 2 | 14 | 12 |
| 8 | cpu-063-pcie-cpu-lanes | 24.7 | 15.4 | 15.6 | 9.1 | 2 | 2 | 11 | 13 |
| 9 | cpu-048-interruptions-exceptions-traps | 24.6 | 13.6 | 14.0 | 10.1 | 2 | 2 | 22 | 15 |
| 10 | cpu-056-extensions-vectorielles | 24.4 | 14.6 | 14.8 | 9.6 | 2 | 2 | 8 | 11 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 14.1 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.8 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 1.1 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.9 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 13.1 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.06, filtres r=0.23, flou r=0.23, degrades r=0.07, keyframes r=-0.11, chemins r=-0.26, textes r=0.28.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 98 sur 100, total 13.8 ms (rafraîchissement 3.6, enregistrement 3.7, rastérisation 10.1) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 61 sur 100, total 19.5 ms (rafraîchissement 8.5, enregistrement 8.7, rastérisation 10.6) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 1.4 ms, maximal 12.8 ms par hologramme.
- passage 2 → 3 : écart médian 1.9 ms, maximal 11.1 ms par hologramme.
- passage 3 → 4 : écart médian 2.0 ms, maximal 26.0 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 3.5 ms, maximale 26.0 ms (cpu-009-binning).


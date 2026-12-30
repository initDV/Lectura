# Mesures d’hologramme (chemin d’export réel, N = 2) · commit 4d2c2a8adabc64620316e6ef911657155b6904a1

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-093-identify-linux-cpu | 22.7 | 13.4 | 13.5 | 9.4 | 2 | 2 | 8 | 10 |
| 2 | cpu-032-l1-data-cache | 22.4 | 12.6 | 12.8 | 9.4 | 2 | 2 | 21 | 20 |
| 3 | cpu-078-resource-bottleneck | 21.9 | 12.7 | 12.8 | 8.7 | 2 | 2 | 12 | 13 |
| 4 | cpu-085-aio-liquid-loop | 21.5 | 11.8 | 11.9 | 9.6 | 2 | 2 | 11 | 13 |
| 5 | cpu-029-branch-prediction | 21.3 | 12.0 | 12.1 | 9.0 | 2 | 2 | 14 | 19 |
| 6 | cpu-095-cpu-100-percent | 21.3 | 12.1 | 12.2 | 9.5 | 2 | 2 | 14 | 12 |
| 7 | cpu-054-riscv-base-extensions | 21.2 | 11.5 | 11.7 | 9.5 | 2 | 2 | 14 | 14 |
| 8 | cpu-090-install-remove-socket | 21.0 | 11.3 | 11.5 | 9.5 | 2 | 2 | 10 | 14 |
| 9 | cpu-084-case-airflow-noise | 20.7 | 12.1 | 12.2 | 8.5 | 2 | 2 | 10 | 10 |
| 10 | cpu-075-latency-throughput | 20.0 | 8.9 | 9.0 | 9.2 | 2 | 2 | 15 | 10 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 12.9 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.4 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 1.7 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.7 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 13.5 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=-0.01, filtres r=0.18, flou r=0.18, degrades r=-0.15, keyframes r=-0.10, chemins r=-0.27, textes r=0.05.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 97 sur 100, total 12.7 ms (rafraîchissement 3.4, enregistrement 3.6, rastérisation 9.2) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 54 sur 100, total 16.5 ms (rafraîchissement 6.7, enregistrement 6.9, rastérisation 9.0) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 1.6 ms, maximal 58.8 ms par hologramme.
- passage 2 → 3 : écart médian 1.6 ms, maximal 16.2 ms par hologramme.
- passage 3 → 4 : écart médian 2.0 ms, maximal 15.3 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 3.1 ms, maximale 16.2 ms (cpu-005-contacts-pga-lga).


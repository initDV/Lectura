# Mesures d’hologramme (chemin d’export réel, N = 2) · commit 385a11cd3f8f96e73347c864690cd5cf90b54705

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-093-identify-linux-cpu | 30.4 | 17.9 | 18.1 | 12.4 | 2 | 2 | 8 | 10 |
| 2 | cpu-086-thermal-sensor-limit | 29.2 | 13.1 | 13.3 | 15.9 | 2 | 2 | 8 | 9 |
| 3 | cpu-032-l1-data-cache | 29.1 | 15.9 | 16.1 | 13.0 | 2 | 2 | 21 | 20 |
| 4 | cpu-074-ipc | 28.7 | 15.2 | 15.4 | 12.6 | 2 | 2 | 7 | 8 |
| 5 | cpu-039-mesi-coherence | 27.6 | 14.7 | 14.9 | 11.9 | 2 | 2 | 32 | 34 |
| 6 | cpu-042-smt-threads | 27.4 | 13.1 | 13.4 | 13.2 | 2 | 2 | 17 | 21 |
| 7 | cpu-075-latency-throughput | 27.4 | 12.9 | 13.1 | 14.0 | 2 | 2 | 15 | 10 |
| 8 | cpu-098-spectre-speculative-execution | 26.9 | 13.0 | 13.3 | 13.7 | 2 | 2 | 9 | 14 |
| 9 | cpu-009-binning | 26.8 | 8.4 | 8.7 | 18.1 | 2 | 2 | 19 | 15 |
| 10 | cpu-084-case-airflow-noise | 26.7 | 14.9 | 15.2 | 12.3 | 2 | 2 | 10 | 10 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 14.6 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.8 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 3.1 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.6 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 15.1 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.00, filtres r=0.30, flou r=0.30, degrades r=-0.08, keyframes r=-0.11, chemins r=-0.24, textes r=0.06.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 100 sur 100, total 14.2 ms (rafraîchissement 4.8, enregistrement 5.1, rastérisation 9.2) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 69 sur 100, total 21.9 ms (rafraîchissement 9.6, enregistrement 9.8, rastérisation 13.2) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 2.3 ms, maximal 24.2 ms par hologramme.
- passage 2 → 3 : écart médian 2.2 ms, maximal 29.3 ms par hologramme.
- passage 3 → 4 : écart médian 2.2 ms, maximal 21.5 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 4.0 ms, maximale 29.3 ms (cpu-009-binning).


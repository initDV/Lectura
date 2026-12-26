# Mesures d’hologramme (chemin d’export réel, N = 2) · commit c25c9834fdb41a9de3bce31ebd561ea401ca58b5

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-032-l1-data-cache | 33.2 | 21.3 | 21.4 | 10.9 | 2 | 2 | 21 | 20 |
| 2 | cpu-084-case-airflow-noise | 31.9 | 21.1 | 21.4 | 10.5 | 2 | 2 | 10 | 10 |
| 3 | cpu-093-identify-linux-cpu | 31.9 | 22.5 | 22.7 | 10.1 | 2 | 2 | 8 | 10 |
| 4 | cpu-001-system-overview | 31.0 | 19.6 | 20.7 | 9.0 | 2 | 2 | 22 | 28 |
| 5 | cpu-100-classical-quantum-processor | 31.0 | 20.9 | 21.0 | 10.0 | 2 | 2 | 14 | 14 |
| 6 | cpu-066-integrated-discrete-gpu | 30.9 | 20.3 | 20.6 | 10.1 | 2 | 2 | 11 | 11 |
| 7 | cpu-070-reset-vector-post | 30.4 | 18.2 | 18.4 | 10.6 | 2 | 2 | 11 | 11 |
| 8 | cpu-024-cycle-instruction | 29.9 | 18.9 | 19.0 | 10.9 | 2 | 2 | 27 | 18 |
| 9 | cpu-042-smt-threads | 29.7 | 19.3 | 19.4 | 10.4 | 2 | 2 | 17 | 21 |
| 10 | cpu-058-apple-silicon-soc | 29.6 | 19.0 | 19.2 | 10.4 | 2 | 2 | 27 | 22 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 16.8 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.9 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 5.1 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.7 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 16.5 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.09, filtres r=0.23, flou r=0.23, degrades r=0.03, keyframes r=-0.08, chemins r=-0.13, textes r=0.16.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 100 sur 100, total 16.2 ms (rafraîchissement 5.3, enregistrement 5.4, rastérisation 10.8) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 91 sur 100, total 19.5 ms (rafraîchissement 11.4, enregistrement 11.5, rastérisation 8.5) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 2.2 ms, maximal 36.9 ms par hologramme.
- passage 2 → 3 : écart médian 2.3 ms, maximal 16.0 ms par hologramme.
- passage 3 → 4 : écart médian 2.6 ms, maximal 30.7 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 4.1 ms, maximale 30.7 ms (cpu-092-choose-by-workload).


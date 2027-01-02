# Mesures d’hologramme (chemin d’export réel, N = 2) · commit b6768a5be1ec18f341b9cccee083d77936e491d4

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-039-mesi-coherence | 35.6 | 22.9 | 23.1 | 10.4 | 2 | 2 | 32 | 34 |
| 2 | cpu-093-identify-linux-cpu | 31.9 | 21.7 | 21.8 | 11.6 | 2 | 2 | 8 | 10 |
| 3 | cpu-032-l1-data-cache | 31.3 | 19.5 | 19.7 | 11.6 | 2 | 2 | 21 | 20 |
| 4 | cpu-001-system-overview | 30.8 | 19.1 | 20.3 | 11.2 | 2 | 2 | 22 | 28 |
| 5 | cpu-084-case-airflow-noise | 30.5 | 17.7 | 17.9 | 10.9 | 2 | 2 | 10 | 10 |
| 6 | cpu-057-intel-core-amd-ryzen | 30.3 | 15.7 | 16.0 | 12.3 | 2 | 2 | 16 | 17 |
| 7 | cpu-095-cpu-100-percent | 30.3 | 18.2 | 18.3 | 12.0 | 2 | 2 | 14 | 12 |
| 8 | cpu-054-riscv-base-extensions | 30.3 | 18.1 | 18.3 | 11.7 | 2 | 2 | 14 | 14 |
| 9 | cpu-073-turbo-boost | 30.0 | 18.4 | 18.6 | 10.7 | 2 | 2 | 15 | 15 |
| 10 | cpu-061-bus-address-data-control | 29.5 | 15.8 | 16.0 | 8.6 | 2 | 2 | 9 | 12 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 16.1 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.8 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 5.3 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.5 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 17.2 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.19, filtres r=0.21, flou r=0.21, degrades r=0.07, keyframes r=-0.05, chemins r=-0.10, textes r=0.03.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 98 sur 100, total 16.2 ms (rafraîchissement 4.5, enregistrement 4.8, rastérisation 11.5) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 58 sur 100, total 23.8 ms (rafraîchissement 12.1, enregistrement 12.3, rastérisation 10.9) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 2.8 ms, maximal 25.4 ms par hologramme.
- passage 2 → 3 : écart médian 3.0 ms, maximal 19.6 ms par hologramme.
- passage 3 → 4 : écart médian 2.8 ms, maximal 17.3 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 4.2 ms, maximale 25.7 ms (cpu-039-mesi-coherence).


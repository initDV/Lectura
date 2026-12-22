# Mesures d’hologramme (chemin d’export réel, N = 2) · commit ddae8446c923eb40ac4166c248ef7b9ea4da03f3

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-039-mesi-coherence | 27.0 | 13.5 | 13.6 | 13.3 | 2 | 2 | 32 | 34 |
| 2 | cpu-100-classical-quantum-processor | 23.2 | 12.4 | 12.5 | 10.4 | 2 | 2 | 14 | 14 |
| 3 | cpu-032-l1-data-cache | 22.4 | 13.1 | 13.2 | 9.2 | 2 | 2 | 21 | 20 |
| 4 | cpu-095-cpu-100-percent | 22.4 | 12.0 | 12.2 | 9.6 | 2 | 2 | 14 | 12 |
| 5 | cpu-093-identify-linux-cpu | 22.3 | 12.5 | 12.6 | 9.2 | 2 | 2 | 8 | 10 |
| 6 | cpu-078-resource-bottleneck | 22.2 | 12.4 | 12.4 | 10.1 | 2 | 2 | 12 | 13 |
| 7 | cpu-015-registres-generaux | 22.2 | 12.1 | 12.2 | 9.8 | 2 | 2 | 20 | 24 |
| 8 | cpu-061-bus-address-data-control | 21.8 | 11.4 | 11.5 | 10.0 | 2 | 2 | 9 | 12 |
| 9 | cpu-084-case-airflow-noise | 21.5 | 12.0 | 12.1 | 9.3 | 2 | 2 | 10 | 10 |
| 10 | cpu-056-extensions-vectorielles | 21.5 | 12.3 | 12.4 | 8.9 | 2 | 2 | 8 | 11 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 14.8 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.4 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 2.5 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.8 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 16.0 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.04, filtres r=0.11, flou r=0.11, degrades r=-0.12, keyframes r=-0.13, chemins r=-0.27, textes r=0.09.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 88 sur 100, total 14.2 ms (rafraîchissement 3.6, enregistrement 3.7, rastérisation 11.2) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 70 sur 100, total 16.0 ms (rafraîchissement 6.7, enregistrement 6.7, rastérisation 9.1) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 1.9 ms, maximal 11.8 ms par hologramme.
- passage 2 → 3 : écart médian 2.1 ms, maximal 13.2 ms par hologramme.
- passage 3 → 4 : écart médian 1.8 ms, maximal 12.5 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 3.0 ms, maximale 13.8 ms (cpu-098-spectre-speculative-execution).


# Mesures d’hologramme (chemin d’export réel, N = 2) · commit 577b19a3ae6ca677d45876af9ea1d27edb9dd806

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-093-identify-linux-cpu | 27.5 | 17.8 | 17.9 | 9.5 | 2 | 2 | 8 | 10 |
| 2 | cpu-095-cpu-100-percent | 26.7 | 16.7 | 16.8 | 9.7 | 2 | 2 | 14 | 12 |
| 3 | cpu-084-case-airflow-noise | 24.1 | 14.4 | 14.5 | 9.0 | 2 | 2 | 10 | 10 |
| 4 | cpu-100-classical-quantum-processor | 24.0 | 14.2 | 14.3 | 9.7 | 2 | 2 | 14 | 14 |
| 5 | cpu-078-resource-bottleneck | 23.5 | 13.8 | 13.9 | 9.6 | 2 | 2 | 12 | 13 |
| 6 | cpu-097-bent-pins-socket-damage | 23.1 | 13.2 | 13.4 | 12.1 | 2 | 2 | 13 | 18 |
| 7 | cpu-063-pcie-cpu-lanes | 22.8 | 13.4 | 13.6 | 8.8 | 2 | 2 | 11 | 13 |
| 8 | cpu-090-install-remove-socket | 22.4 | 11.8 | 11.9 | 9.7 | 2 | 2 | 10 | 14 |
| 9 | cpu-073-turbo-boost | 22.3 | 13.5 | 13.6 | 8.7 | 2 | 2 | 15 | 15 |
| 10 | cpu-096-no-post-diagnostic | 21.9 | 10.9 | 11.0 | 9.8 | 2 | 2 | 12 | 15 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 11.9 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.2 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 0.8 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.9 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 13.4 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.04, filtres r=0.20, flou r=0.20, degrades r=-0.07, keyframes r=-0.19, chemins r=-0.19, textes r=0.17.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 99 sur 100, total 13.2 ms (rafraîchissement 3.7, enregistrement 3.8, rastérisation 9.4) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 91 sur 100, total 15.7 ms (rafraîchissement 7.0, enregistrement 7.1, rastérisation 8.5) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 2.0 ms, maximal 26.2 ms par hologramme.
- passage 2 → 3 : écart médian 2.4 ms, maximal 10.7 ms par hologramme.
- passage 3 → 4 : écart médian 2.2 ms, maximal 15.5 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 3.6 ms, maximale 15.5 ms (cpu-022-decodage-microcode).


# Mesures d’hologramme (chemin d’export réel, N = 2) · commit a661ccd058d0c684f1eacd1f58c6e8e559f6f670

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-032-l1-data-cache | 29.2 | 18.1 | 18.2 | 10.6 | 2 | 2 | 21 | 20 |
| 2 | cpu-084-case-airflow-noise | 28.4 | 14.9 | 15.0 | 10.9 | 2 | 2 | 10 | 10 |
| 3 | cpu-093-identify-linux-cpu | 28.0 | 17.6 | 17.7 | 10.1 | 2 | 2 | 8 | 10 |
| 4 | cpu-042-smt-threads | 27.7 | 16.5 | 16.6 | 11.2 | 2 | 2 | 17 | 21 |
| 5 | cpu-096-no-post-diagnostic | 27.2 | 13.7 | 13.9 | 13.3 | 2 | 2 | 12 | 15 |
| 6 | cpu-039-mesi-coherence | 27.1 | 17.7 | 17.8 | 10.7 | 2 | 2 | 32 | 34 |
| 7 | cpu-070-reset-vector-post | 27.1 | 14.5 | 14.7 | 11.3 | 2 | 2 | 11 | 11 |
| 8 | cpu-097-bent-pins-socket-damage | 25.9 | 15.4 | 15.6 | 10.3 | 2 | 2 | 13 | 18 |
| 9 | cpu-095-cpu-100-percent | 25.7 | 15.6 | 15.6 | 10.4 | 2 | 2 | 14 | 12 |
| 10 | cpu-068-socket-chipset-bios | 25.7 | 13.0 | 13.1 | 10.7 | 2 | 2 | 10 | 14 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 14.8 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.6 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 2.7 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.7 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 16.5 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.15, filtres r=0.22, flou r=0.22, degrades r=0.05, keyframes r=-0.10, chemins r=-0.15, textes r=0.10.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 100 sur 100, total 13.7 ms (rafraîchissement 3.6, enregistrement 3.7, rastérisation 10.7) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 72 sur 100, total 19.4 ms (rafraîchissement 9.1, enregistrement 9.2, rastérisation 10.1) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 2.0 ms, maximal 15.1 ms par hologramme.
- passage 2 → 3 : écart médian 2.0 ms, maximal 14.8 ms par hologramme.
- passage 3 → 4 : écart médian 2.0 ms, maximal 13.5 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 2.9 ms, maximale 14.8 ms (cpu-022-decodage-microcode).


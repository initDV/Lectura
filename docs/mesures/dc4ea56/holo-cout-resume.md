# Mesures d’hologramme (chemin d’export réel, N = 2) · commit dc4ea56fdcd45d2e55ac8087ec67882e715b634e

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-093-identify-linux-cpu | 29.6 | 20.7 | 20.9 | 9.8 | 2 | 2 | 8 | 10 |
| 2 | cpu-032-l1-data-cache | 25.6 | 16.7 | 16.9 | 9.0 | 2 | 2 | 21 | 20 |
| 3 | cpu-090-install-remove-socket | 24.2 | 15.6 | 15.7 | 9.2 | 2 | 2 | 10 | 14 |
| 4 | cpu-067-nvme-dma | 24.0 | 14.3 | 14.4 | 8.9 | 2 | 2 | 11 | 12 |
| 5 | cpu-095-cpu-100-percent | 23.9 | 14.8 | 14.8 | 9.1 | 2 | 2 | 14 | 12 |
| 6 | cpu-074-ipc | 23.9 | 14.2 | 14.4 | 9.2 | 2 | 2 | 7 | 8 |
| 7 | cpu-042-smt-threads | 23.7 | 13.6 | 13.8 | 9.6 | 2 | 2 | 17 | 21 |
| 8 | cpu-084-case-airflow-noise | 23.6 | 15.5 | 15.6 | 8.1 | 2 | 2 | 10 | 10 |
| 9 | cpu-029-branch-prediction | 23.5 | 13.9 | 14.1 | 9.6 | 2 | 2 | 14 | 19 |
| 10 | cpu-064-memory-channels | 23.3 | 15.0 | 15.1 | 8.4 | 2 | 2 | 17 | 19 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 12.9 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.8 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 3.3 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.6 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 14.5 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.08, filtres r=0.29, flou r=0.29, degrades r=0.00, keyframes r=-0.12, chemins r=-0.18, textes r=0.14.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 100 sur 100, total 12.2 ms (rafraîchissement 3.9, enregistrement 4.0, rastérisation 7.4) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 23 sur 100, total 22.5 ms (rafraîchissement 13.4, enregistrement 13.6, rastérisation 8.8) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 2.0 ms, maximal 13.4 ms par hologramme.
- passage 2 → 3 : écart médian 2.2 ms, maximal 12.2 ms par hologramme.
- passage 3 → 4 : écart médian 2.1 ms, maximal 22.9 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 3.2 ms, maximale 22.9 ms (cpu-062-ring-mesh-fabric).


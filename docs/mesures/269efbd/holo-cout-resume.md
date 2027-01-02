# Mesures d’hologramme (chemin d’export réel, N = 2) · commit 269efbd6f7bac9930e644eeda06b548f7184fbf5

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-093-identify-linux-cpu | 31.5 | 21.8 | 22.0 | 9.8 | 2 | 2 | 8 | 10 |
| 2 | cpu-032-l1-data-cache | 30.9 | 22.9 | 23.1 | 5.2 | 2 | 2 | 21 | 20 |
| 3 | cpu-058-apple-silicon-soc | 29.3 | 15.5 | 15.8 | 13.5 | 2 | 2 | 27 | 22 |
| 4 | cpu-085-aio-liquid-loop | 26.5 | 15.7 | 15.9 | 9.2 | 2 | 2 | 11 | 13 |
| 5 | cpu-095-cpu-100-percent | 26.3 | 16.7 | 16.8 | 8.6 | 2 | 2 | 14 | 12 |
| 6 | cpu-097-bent-pins-socket-damage | 26.1 | 16.4 | 16.7 | 9.1 | 2 | 2 | 13 | 18 |
| 7 | cpu-056-extensions-vectorielles | 25.9 | 16.4 | 16.6 | 9.3 | 2 | 2 | 8 | 11 |
| 8 | cpu-039-mesi-coherence | 25.0 | 15.4 | 15.6 | 9.5 | 2 | 2 | 32 | 34 |
| 9 | cpu-084-case-airflow-noise | 24.6 | 16.0 | 16.1 | 8.5 | 2 | 2 | 10 | 10 |
| 10 | cpu-067-nvme-dma | 24.5 | 15.5 | 15.7 | 8.9 | 2 | 2 | 11 | 12 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 15.5 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.4 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 2.8 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.8 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 16.2 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.09, filtres r=0.21, flou r=0.21, degrades r=0.04, keyframes r=-0.12, chemins r=-0.11, textes r=0.17.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 98 sur 100, total 14.1 ms (rafraîchissement 5.0, enregistrement 5.2, rastérisation 8.9) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 73 sur 100, total 19.0 ms (rafraîchissement 9.8, enregistrement 10.0, rastérisation 9.4) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 2.4 ms, maximal 26.5 ms par hologramme.
- passage 2 → 3 : écart médian 2.6 ms, maximal 30.0 ms par hologramme.
- passage 3 → 4 : écart médian 2.8 ms, maximal 30.0 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 3.8 ms, maximale 30.0 ms (cpu-077-amdahl-parallel-speedup).


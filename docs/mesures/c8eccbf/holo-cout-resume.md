# Mesures d’hologramme (chemin d’export réel, N = 2) · commit c8eccbfea75f6922a9c0db2ee473fdf76c74899f

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-032-l1-data-cache | 30.4 | 20.4 | 20.5 | 9.0 | 2 | 2 | 21 | 20 |
| 2 | cpu-084-case-airflow-noise | 29.0 | 19.1 | 19.2 | 10.3 | 2 | 2 | 10 | 10 |
| 3 | cpu-093-identify-linux-cpu | 27.4 | 19.0 | 19.2 | 9.6 | 2 | 2 | 8 | 10 |
| 4 | cpu-039-mesi-coherence | 26.3 | 16.6 | 16.7 | 9.7 | 2 | 2 | 32 | 34 |
| 5 | cpu-067-nvme-dma | 26.2 | 16.7 | 16.8 | 9.4 | 2 | 2 | 11 | 12 |
| 6 | cpu-095-cpu-100-percent | 26.0 | 16.0 | 16.1 | 9.7 | 2 | 2 | 14 | 12 |
| 7 | cpu-078-resource-bottleneck | 25.9 | 17.5 | 17.6 | 9.2 | 2 | 2 | 12 | 13 |
| 8 | cpu-075-latency-throughput | 25.9 | 15.1 | 15.2 | 9.8 | 2 | 2 | 15 | 10 |
| 9 | cpu-046-affinite-cpu-cpuset | 25.9 | 15.3 | 15.5 | 9.2 | 2 | 2 | 22 | 17 |
| 10 | cpu-068-socket-chipset-bios | 25.8 | 15.5 | 15.6 | 9.8 | 2 | 2 | 10 | 14 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 15.5 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.4 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 2.7 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.8 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 15.2 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.02, filtres r=-0.02, flou r=-0.02, degrades r=-0.04, keyframes r=-0.10, chemins r=-0.25, textes r=0.16.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 45 sur 100, total 22.1 ms (rafraîchissement 5.6, enregistrement 6.1, rastérisation 14.8) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 73 sur 100, total 19.0 ms (rafraîchissement 9.1, enregistrement 9.3, rastérisation 9.7) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 1.8 ms, maximal 19.9 ms par hologramme.
- passage 2 → 3 : écart médian 2.0 ms, maximal 15.8 ms par hologramme.
- passage 3 → 4 : écart médian 2.3 ms, maximal 22.0 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 3.5 ms, maximale 23.2 ms (cpu-073-turbo-boost).


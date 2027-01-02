# Mesures d’hologramme (chemin d’export réel, N = 2) · commit 3dccc984f437702252f37b32f39a6dcf0119b8e1

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-026-conflit-structurel | 30.9 | 16.3 | 16.5 | 14.4 | 2 | 2 | 18 | 16 |
| 2 | cpu-095-cpu-100-percent | 29.4 | 19.2 | 19.4 | 10.1 | 2 | 2 | 14 | 12 |
| 3 | cpu-093-identify-linux-cpu | 28.3 | 18.3 | 18.5 | 10.4 | 2 | 2 | 8 | 10 |
| 4 | cpu-067-nvme-dma | 27.1 | 16.6 | 16.8 | 10.2 | 2 | 2 | 11 | 12 |
| 5 | cpu-039-mesi-coherence | 26.8 | 18.4 | 18.5 | 9.2 | 2 | 2 | 32 | 34 |
| 6 | cpu-085-aio-liquid-loop | 26.7 | 16.0 | 16.2 | 10.5 | 2 | 2 | 11 | 13 |
| 7 | cpu-037-ensembles-voies-tags | 26.6 | 15.0 | 15.1 | 10.9 | 2 | 2 | 8 | 10 |
| 8 | cpu-063-pcie-cpu-lanes | 26.6 | 16.8 | 16.9 | 10.1 | 2 | 2 | 11 | 13 |
| 9 | cpu-075-latency-throughput | 26.5 | 17.4 | 17.6 | 10.1 | 2 | 2 | 15 | 10 |
| 10 | cpu-084-case-airflow-noise | 26.2 | 15.8 | 16.0 | 10.3 | 2 | 2 | 10 | 10 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 13.8 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.2 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 1.9 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.9 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 14.0 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=-0.00, filtres r=0.26, flou r=0.26, degrades r=-0.04, keyframes r=-0.14, chemins r=-0.24, textes r=0.15.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 100 sur 100, total 13.2 ms (rafraîchissement 3.8, enregistrement 4.0, rastérisation 9.2) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 85 sur 100, total 18.4 ms (rafraîchissement 9.6, enregistrement 9.8, rastérisation 9.3) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 1.9 ms, maximal 11.7 ms par hologramme.
- passage 2 → 3 : écart médian 1.9 ms, maximal 23.9 ms par hologramme.
- passage 3 → 4 : écart médian 1.7 ms, maximal 17.3 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 3.5 ms, maximale 23.9 ms (cpu-026-conflit-structurel).


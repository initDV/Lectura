# Mesures d’hologramme (chemin d’export réel, N = 2) · commit 24c004149729b8be95d2dc46c916c94772d6dffd

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-032-l1-data-cache | 30.9 | 17.8 | 18.0 | 13.7 | 2 | 2 | 21 | 20 |
| 2 | cpu-093-identify-linux-cpu | 29.4 | 18.4 | 18.6 | 10.8 | 2 | 2 | 8 | 10 |
| 3 | cpu-095-cpu-100-percent | 28.4 | 14.9 | 15.1 | 13.3 | 2 | 2 | 14 | 12 |
| 4 | cpu-067-nvme-dma | 28.0 | 15.4 | 15.6 | 12.4 | 2 | 2 | 11 | 12 |
| 5 | cpu-056-extensions-vectorielles | 27.8 | 13.6 | 13.8 | 13.6 | 2 | 2 | 8 | 11 |
| 6 | cpu-037-ensembles-voies-tags | 27.8 | 13.9 | 14.2 | 10.9 | 2 | 2 | 8 | 10 |
| 7 | cpu-071-quartz-clock-pll | 27.7 | 12.9 | 13.1 | 13.7 | 2 | 2 | 7 | 8 |
| 8 | cpu-078-resource-bottleneck | 27.4 | 13.7 | 13.9 | 13.5 | 2 | 2 | 12 | 13 |
| 9 | cpu-039-mesi-coherence | 27.1 | 16.1 | 16.3 | 11.5 | 2 | 2 | 32 | 34 |
| 10 | cpu-075-latency-throughput | 26.9 | 13.7 | 13.9 | 13.0 | 2 | 2 | 15 | 10 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 13.6 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.4 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 1.9 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.8 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 14.0 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.07, filtres r=0.21, flou r=0.21, degrades r=-0.04, keyframes r=-0.13, chemins r=-0.23, textes r=0.17.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 98 sur 100, total 16.1 ms (rafraîchissement 4.1, enregistrement 4.4, rastérisation 11.8) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 51 sur 100, total 22.9 ms (rafraîchissement 9.6, enregistrement 9.9, rastérisation 12.8) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 2.6 ms, maximal 12.4 ms par hologramme.
- passage 2 → 3 : écart médian 2.0 ms, maximal 28.5 ms par hologramme.
- passage 3 → 4 : écart médian 2.4 ms, maximal 28.8 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 3.2 ms, maximale 28.8 ms (cpu-046-affinite-cpu-cpuset).


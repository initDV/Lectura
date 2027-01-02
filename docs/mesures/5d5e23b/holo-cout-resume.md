# Mesures d’hologramme (chemin d’export réel, N = 2) · commit 5d5e23b0a2128d9df03bedc27ff753751a33b80a

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-093-identify-linux-cpu | 29.6 | 17.2 | 17.5 | 11.8 | 2 | 2 | 8 | 10 |
| 2 | cpu-095-cpu-100-percent | 28.9 | 16.5 | 16.7 | 12.5 | 2 | 2 | 14 | 12 |
| 3 | cpu-037-ensembles-voies-tags | 28.5 | 15.2 | 15.4 | 13.1 | 2 | 2 | 8 | 10 |
| 4 | cpu-032-l1-data-cache | 27.8 | 15.2 | 15.4 | 13.4 | 2 | 2 | 21 | 20 |
| 5 | cpu-075-latency-throughput | 27.8 | 13.9 | 14.1 | 11.8 | 2 | 2 | 15 | 10 |
| 6 | cpu-039-mesi-coherence | 27.6 | 14.9 | 15.1 | 12.5 | 2 | 2 | 32 | 34 |
| 7 | cpu-084-case-airflow-noise | 27.0 | 13.9 | 14.2 | 12.4 | 2 | 2 | 10 | 10 |
| 8 | cpu-067-nvme-dma | 26.6 | 13.6 | 13.8 | 12.8 | 2 | 2 | 11 | 12 |
| 9 | cpu-078-resource-bottleneck | 26.3 | 14.0 | 14.3 | 11.7 | 2 | 2 | 12 | 13 |
| 10 | cpu-083-heatpipes-heatsink | 26.1 | 10.9 | 11.1 | 13.5 | 2 | 2 | 7 | 11 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 13.8 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.4 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 1.9 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.8 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 14.2 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=-0.05, filtres r=0.16, flou r=0.16, degrades r=-0.14, keyframes r=-0.22, chemins r=-0.30, textes r=0.19.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 94 sur 100, total 18.0 ms (rafraîchissement 4.7, enregistrement 4.9, rastérisation 12.9) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 62 sur 100, total 21.5 ms (rafraîchissement 8.4, enregistrement 8.6, rastérisation 12.9) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 1.8 ms, maximal 16.3 ms par hologramme.
- passage 2 → 3 : écart médian 1.6 ms, maximal 12.6 ms par hologramme.
- passage 3 → 4 : écart médian 1.3 ms, maximal 16.5 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 2.6 ms, maximale 16.5 ms (cpu-001-system-overview).


# Mesures d’hologramme (chemin d’export réel, N = 2) · commit e8220332004108f527f4b45429ac02a3dbc9e7ab

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-093-identify-linux-cpu | 35.9 | 17.9 | 18.2 | 16.7 | 2 | 2 | 8 | 10 |
| 2 | cpu-032-l1-data-cache | 30.0 | 16.5 | 16.7 | 13.3 | 2 | 2 | 21 | 20 |
| 3 | cpu-096-no-post-diagnostic | 29.7 | 14.2 | 14.4 | 14.2 | 2 | 2 | 12 | 15 |
| 4 | cpu-067-nvme-dma | 29.7 | 16.2 | 16.4 | 13.3 | 2 | 2 | 11 | 12 |
| 5 | cpu-087-thermal-throttling | 29.5 | 11.4 | 11.6 | 16.1 | 2 | 2 | 10 | 14 |
| 6 | cpu-078-resource-bottleneck | 29.3 | 14.5 | 14.7 | 12.9 | 2 | 2 | 12 | 13 |
| 7 | cpu-095-cpu-100-percent | 28.8 | 15.7 | 15.9 | 12.6 | 2 | 2 | 14 | 12 |
| 8 | cpu-037-ensembles-voies-tags | 28.2 | 15.3 | 15.6 | 12.3 | 2 | 2 | 8 | 10 |
| 9 | cpu-039-mesi-coherence | 27.7 | 14.2 | 14.4 | 13.1 | 2 | 2 | 32 | 34 |
| 10 | cpu-084-case-airflow-noise | 27.6 | 14.5 | 14.7 | 13.0 | 2 | 2 | 10 | 10 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 13.8 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.6 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 3.1 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.7 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 15.0 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=-0.04, filtres r=0.22, flou r=0.22, degrades r=-0.13, keyframes r=-0.12, chemins r=-0.21, textes r=0.15.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 100 sur 100, total 15.9 ms (rafraîchissement 5.5, enregistrement 5.8, rastérisation 10.1) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 85 sur 100, total 20.1 ms (rafraîchissement 10.4, enregistrement 10.7, rastérisation 9.6) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 2.2 ms, maximal 21.2 ms par hologramme.
- passage 2 → 3 : écart médian 2.0 ms, maximal 24.3 ms par hologramme.
- passage 3 → 4 : écart médian 2.7 ms, maximal 15.4 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 4.1 ms, maximale 24.3 ms (cpu-014-unite-controle).


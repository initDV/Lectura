# Mesures d’hologramme (chemin d’export réel, N = 2) · commit 2dbb837e756f62b56aba17fdd9644400fa315ac4

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-001-system-overview | 61.5 | 41.4 | 43.4 | 7.6 | 2 | 2 | 22 | 28 |
| 2 | cpu-032-l1-data-cache | 37.2 | 21.0 | 21.4 | 15.8 | 2 | 2 | 21 | 20 |
| 3 | cpu-087-thermal-throttling | 36.8 | 17.8 | 18.1 | 17.2 | 2 | 2 | 10 | 14 |
| 4 | cpu-039-mesi-coherence | 36.3 | 20.9 | 21.3 | 15.1 | 2 | 2 | 32 | 34 |
| 5 | cpu-067-nvme-dma | 36.3 | 19.0 | 19.4 | 16.2 | 2 | 2 | 11 | 12 |
| 6 | cpu-037-ensembles-voies-tags | 34.9 | 20.9 | 21.2 | 11.5 | 2 | 2 | 8 | 10 |
| 7 | cpu-084-case-airflow-noise | 34.4 | 19.5 | 19.8 | 14.6 | 2 | 2 | 10 | 10 |
| 8 | cpu-056-extensions-vectorielles | 34.1 | 18.1 | 18.5 | 14.8 | 2 | 2 | 8 | 11 |
| 9 | cpu-059-snapdragon-soc-mobile | 34.0 | 16.2 | 16.6 | 16.1 | 2 | 2 | 16 | 15 |
| 10 | cpu-100-classical-quantum-processor | 33.9 | 18.9 | 19.7 | 13.5 | 2 | 2 | 14 | 14 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 15.2 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.8 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 6.0 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.6 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 16.8 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.29, filtres r=0.20, flou r=0.20, degrades r=0.09, keyframes r=-0.00, chemins r=0.10, textes r=-0.00.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 98 sur 100, total 18.7 ms (rafraîchissement 6.0, enregistrement 6.5, rastérisation 14.0) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 66 sur 100, total 27.6 ms (rafraîchissement 12.1, enregistrement 12.4, rastérisation 15.0) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 3.3 ms, maximal 41.8 ms par hologramme.
- passage 2 → 3 : écart médian 3.2 ms, maximal 36.2 ms par hologramme.
- passage 3 → 4 : écart médian 2.9 ms, maximal 50.9 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 4.7 ms, maximale 50.9 ms (cpu-001-system-overview).


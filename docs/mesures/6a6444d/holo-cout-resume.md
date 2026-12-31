# Mesures d’hologramme (chemin d’export réel, N = 2) · commit 6a6444d8aa592b2886b2bea645c6ba1faa476994

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-032-l1-data-cache | 36.4 | 22.2 | 22.7 | 12.0 | 2 | 2 | 21 | 20 |
| 2 | cpu-039-mesi-coherence | 33.8 | 21.6 | 21.9 | 13.0 | 2 | 2 | 32 | 34 |
| 3 | cpu-093-identify-linux-cpu | 33.0 | 21.5 | 21.9 | 11.3 | 2 | 2 | 8 | 10 |
| 4 | cpu-084-case-airflow-noise | 32.8 | 19.5 | 19.8 | 13.0 | 2 | 2 | 10 | 10 |
| 5 | cpu-096-no-post-diagnostic | 32.0 | 21.8 | 22.1 | 11.5 | 2 | 2 | 12 | 15 |
| 6 | cpu-078-resource-bottleneck | 31.7 | 19.8 | 20.1 | 11.6 | 2 | 2 | 12 | 13 |
| 7 | cpu-037-ensembles-voies-tags | 31.7 | 19.6 | 19.9 | 11.4 | 2 | 2 | 8 | 10 |
| 8 | cpu-095-cpu-100-percent | 31.5 | 21.4 | 21.8 | 11.2 | 2 | 2 | 14 | 12 |
| 9 | cpu-070-reset-vector-post | 31.4 | 18.5 | 18.9 | 12.2 | 2 | 2 | 11 | 11 |
| 10 | cpu-063-pcie-cpu-lanes | 31.1 | 18.1 | 18.4 | 12.4 | 2 | 2 | 11 | 13 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 13.9 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.4 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 1.9 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.8 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 14.8 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.13, filtres r=0.27, flou r=0.27, degrades r=0.06, keyframes r=-0.08, chemins r=-0.15, textes r=0.10.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 100 sur 100, total 17.1 ms (rafraîchissement 5.9, enregistrement 6.3, rastérisation 10.9) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 74 sur 100, total 24.2 ms (rafraîchissement 12.3, enregistrement 12.6, rastérisation 11.8) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 2.4 ms, maximal 33.6 ms par hologramme.
- passage 2 → 3 : écart médian 1.7 ms, maximal 27.3 ms par hologramme.
- passage 3 → 4 : écart médian 1.9 ms, maximal 34.5 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 3.3 ms, maximale 34.5 ms (cpu-014-unite-controle).


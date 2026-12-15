# Mesures d’hologramme (chemin d’export réel, N = 2) · commit ae8a3c2bf3dc2cf8927175161a44206e3703bdb4

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-095-cpu-100-percent | 34.5 | 21.1 | 21.3 | 13.5 | 2 | 2 | 14 | 12 |
| 2 | cpu-093-identify-linux-cpu | 29.5 | 18.4 | 18.6 | 11.6 | 2 | 2 | 8 | 10 |
| 3 | cpu-050-numa-sockets-memoire | 28.7 | 19.7 | 19.9 | 9.9 | 2 | 2 | 21 | 17 |
| 4 | cpu-032-l1-data-cache | 28.3 | 14.7 | 14.9 | 13.4 | 2 | 2 | 21 | 20 |
| 5 | cpu-037-ensembles-voies-tags | 27.8 | 13.9 | 14.2 | 13.6 | 2 | 2 | 8 | 10 |
| 6 | cpu-039-mesi-coherence | 27.5 | 14.8 | 15.1 | 12.0 | 2 | 2 | 32 | 34 |
| 7 | cpu-084-case-airflow-noise | 27.0 | 15.3 | 15.5 | 11.2 | 2 | 2 | 10 | 10 |
| 8 | cpu-042-smt-threads | 26.9 | 14.2 | 14.4 | 11.6 | 2 | 2 | 17 | 21 |
| 9 | cpu-059-snapdragon-soc-mobile | 26.9 | 13.3 | 13.5 | 13.4 | 2 | 2 | 16 | 15 |
| 10 | cpu-067-nvme-dma | 26.3 | 14.6 | 14.8 | 11.9 | 2 | 2 | 11 | 12 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 15.8 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.6 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 4.2 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.7 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 16.1 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.11, filtres r=0.13, flou r=0.13, degrades r=-0.01, keyframes r=-0.20, chemins r=-0.13, textes r=0.18.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 90 sur 100, total 19.0 ms (rafraîchissement 4.4, enregistrement 4.6, rastérisation 14.1) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 60 sur 100, total 22.0 ms (rafraîchissement 9.3, enregistrement 9.5, rastérisation 12.9) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 2.3 ms, maximal 12.4 ms par hologramme.
- passage 2 → 3 : écart médian 2.1 ms, maximal 32.6 ms par hologramme.
- passage 3 → 4 : écart médian 2.1 ms, maximal 26.2 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 3.6 ms, maximale 32.6 ms (cpu-095-cpu-100-percent).


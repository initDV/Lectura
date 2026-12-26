# Mesures d’hologramme (chemin d’export réel, N = 2) · commit 0d31ec4f26e2918cb8ae5317485c8c75c01d7d02

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-001-system-overview | 50.2 | 40.1 | 41.9 | 2.5 | 2 | 2 | 22 | 28 |
| 2 | cpu-067-nvme-dma | 35.3 | 23.0 | 23.2 | 11.7 | 2 | 2 | 11 | 12 |
| 3 | cpu-095-cpu-100-percent | 34.1 | 21.3 | 21.5 | 12.0 | 2 | 2 | 14 | 12 |
| 4 | cpu-039-mesi-coherence | 32.0 | 20.6 | 20.7 | 11.1 | 2 | 2 | 32 | 34 |
| 5 | cpu-084-case-airflow-noise | 30.6 | 20.4 | 20.6 | 11.5 | 2 | 2 | 10 | 10 |
| 6 | cpu-044-topologie-coeurs-clusters | 30.5 | 17.6 | 17.8 | 11.8 | 2 | 2 | 31 | 23 |
| 7 | cpu-093-identify-linux-cpu | 30.5 | 20.7 | 20.8 | 10.2 | 2 | 2 | 8 | 10 |
| 8 | cpu-032-l1-data-cache | 30.2 | 18.3 | 18.5 | 11.7 | 2 | 2 | 21 | 20 |
| 9 | cpu-015-registres-generaux | 29.6 | 18.3 | 18.4 | 12.0 | 2 | 2 | 20 | 24 |
| 10 | cpu-096-no-post-diagnostic | 29.3 | 17.9 | 18.0 | 11.2 | 2 | 2 | 12 | 15 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 18.1 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.6 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 5.7 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.7 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 18.8 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.29, filtres r=0.20, flou r=0.20, degrades r=0.12, keyframes r=-0.05, chemins r=0.07, textes r=0.07.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 99 sur 100, total 16.0 ms (rafraîchissement 4.6, enregistrement 4.7, rastérisation 11.7) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 83 sur 100, total 21.5 ms (rafraîchissement 10.9, enregistrement 11.1, rastérisation 11.0) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 2.7 ms, maximal 21.6 ms par hologramme.
- passage 2 → 3 : écart médian 2.4 ms, maximal 36.8 ms par hologramme.
- passage 3 → 4 : écart médian 2.7 ms, maximal 12.0 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 3.5 ms, maximale 45.9 ms (cpu-001-system-overview).


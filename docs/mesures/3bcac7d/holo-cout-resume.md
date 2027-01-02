# Mesures d’hologramme (chemin d’export réel, N = 2) · commit 3bcac7d06018d6cede20917cc38e24691749f1a0

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-093-identify-linux-cpu | 30.0 | 18.5 | 18.7 | 12.1 | 2 | 2 | 8 | 10 |
| 2 | cpu-001-system-overview | 26.6 | 14.5 | 15.3 | 12.6 | 2 | 2 | 22 | 28 |
| 3 | cpu-039-mesi-coherence | 26.6 | 15.4 | 15.6 | 11.0 | 2 | 2 | 32 | 34 |
| 4 | cpu-044-topologie-coeurs-clusters | 26.4 | 13.9 | 14.1 | 12.3 | 2 | 2 | 31 | 23 |
| 5 | cpu-067-nvme-dma | 26.1 | 13.7 | 13.9 | 12.3 | 2 | 2 | 11 | 12 |
| 6 | cpu-084-case-airflow-noise | 26.1 | 13.9 | 14.1 | 11.0 | 2 | 2 | 10 | 10 |
| 7 | cpu-019-simd-lanes | 25.7 | 10.7 | 10.8 | 13.7 | 2 | 2 | 13 | 18 |
| 8 | cpu-100-classical-quantum-processor | 25.5 | 12.1 | 12.2 | 13.3 | 2 | 2 | 14 | 14 |
| 9 | cpu-064-memory-channels | 25.4 | 12.7 | 12.9 | 12.4 | 2 | 2 | 17 | 19 |
| 10 | cpu-095-cpu-100-percent | 25.3 | 13.8 | 13.9 | 11.6 | 2 | 2 | 14 | 12 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 17.2 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.8 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 6.6 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.6 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 18.0 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.12, filtres r=0.23, flou r=0.23, degrades r=0.05, keyframes r=-0.17, chemins r=-0.13, textes r=0.16.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 98 sur 100, total 14.1 ms (rafraîchissement 4.4, enregistrement 4.6, rastérisation 9.0) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 53 sur 100, total 22.0 ms (rafraîchissement 8.6, enregistrement 8.8, rastérisation 13.2) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 2.0 ms, maximal 14.6 ms par hologramme.
- passage 2 → 3 : écart médian 2.9 ms, maximal 18.3 ms par hologramme.
- passage 3 → 4 : écart médian 2.3 ms, maximal 15.4 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 3.7 ms, maximale 18.3 ms (cpu-001-system-overview).


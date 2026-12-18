# Mesures d’hologramme (chemin d’export réel, N = 2) · commit 0f816548e9f634ef096196ed16b116cd880df1ee

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-032-l1-data-cache | 34.6 | 23.0 | 23.2 | 12.2 | 2 | 2 | 21 | 20 |
| 2 | cpu-001-system-overview | 31.4 | 19.1 | 19.3 | 9.9 | 2 | 2 | 22 | 28 |
| 3 | cpu-093-identify-linux-cpu | 31.2 | 21.3 | 21.4 | 9.8 | 2 | 2 | 8 | 10 |
| 4 | cpu-039-mesi-coherence | 30.9 | 22.6 | 22.8 | 10.0 | 2 | 2 | 32 | 34 |
| 5 | cpu-070-reset-vector-post | 30.8 | 19.2 | 19.4 | 11.4 | 2 | 2 | 11 | 11 |
| 6 | cpu-084-case-airflow-noise | 30.2 | 18.2 | 18.3 | 11.5 | 2 | 2 | 10 | 10 |
| 7 | cpu-056-extensions-vectorielles | 30.0 | 16.3 | 16.4 | 11.5 | 2 | 2 | 8 | 11 |
| 8 | cpu-058-apple-silicon-soc | 29.9 | 18.6 | 18.8 | 11.1 | 2 | 2 | 27 | 22 |
| 9 | cpu-040-tlb-traduction-adresse | 29.6 | 15.5 | 15.7 | 11.5 | 2 | 2 | 18 | 15 |
| 10 | cpu-067-nvme-dma | 29.6 | 19.5 | 19.7 | 11.6 | 2 | 2 | 11 | 12 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 16.8 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.6 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 5.7 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.7 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 17.3 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.15, filtres r=0.23, flou r=0.23, degrades r=0.02, keyframes r=-0.13, chemins r=-0.13, textes r=0.15.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 99 sur 100, total 17.0 ms (rafraîchissement 5.2, enregistrement 5.3, rastérisation 11.7) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 74 sur 100, total 23.0 ms (rafraîchissement 11.4, enregistrement 11.5, rastérisation 11.5) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 2.9 ms, maximal 44.5 ms par hologramme.
- passage 2 → 3 : écart médian 2.8 ms, maximal 40.2 ms par hologramme.
- passage 3 → 4 : écart médian 2.2 ms, maximal 35.9 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 4.3 ms, maximale 40.2 ms (cpu-012-topologie-package-coeurs).


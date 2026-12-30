# Mesures d’hologramme (chemin d’export réel, N = 2) · commit 17eb596227c41063e15ead96c13165f8641264db

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-003-substrat-interposeur | 38.7 | 23.1 | 23.5 | 10.4 | 2 | 2 | 15 | 13 |
| 2 | cpu-037-ensembles-voies-tags | 36.8 | 22.2 | 22.9 | 14.1 | 2 | 2 | 8 | 10 |
| 3 | cpu-001-system-overview | 36.6 | 31.3 | 32.9 | 3.7 | 2 | 2 | 22 | 28 |
| 4 | cpu-093-identify-linux-cpu | 35.8 | 23.5 | 23.8 | 12.0 | 2 | 2 | 8 | 10 |
| 5 | cpu-064-memory-channels | 35.2 | 19.8 | 20.2 | 14.9 | 2 | 2 | 17 | 19 |
| 6 | cpu-067-nvme-dma | 34.5 | 20.2 | 20.7 | 13.8 | 2 | 2 | 11 | 12 |
| 7 | cpu-032-l1-data-cache | 34.1 | 21.7 | 22.4 | 11.7 | 2 | 2 | 21 | 20 |
| 8 | cpu-100-classical-quantum-processor | 33.9 | 20.8 | 21.1 | 12.8 | 2 | 2 | 14 | 14 |
| 9 | cpu-026-conflit-structurel | 33.9 | 13.3 | 14.6 | 10.6 | 2 | 2 | 18 | 16 |
| 10 | cpu-084-case-airflow-noise | 33.6 | 20.9 | 21.2 | 11.9 | 2 | 2 | 10 | 10 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 14.4 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.8 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 5.8 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.6 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 15.2 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.09, filtres r=0.16, flou r=0.16, degrades r=-0.00, keyframes r=-0.19, chemins r=-0.02, textes r=0.18.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 96 sur 100, total 20.3 ms (rafraîchissement 6.6, enregistrement 6.9, rastérisation 13.0) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 63 sur 100, total 25.9 ms (rafraîchissement 12.1, enregistrement 12.4, rastérisation 13.2) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 2.1 ms, maximal 33.2 ms par hologramme.
- passage 2 → 3 : écart médian 2.5 ms, maximal 21.3 ms par hologramme.
- passage 3 → 4 : écart médian 2.6 ms, maximal 25.8 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 4.6 ms, maximale 30.3 ms (cpu-003-substrat-interposeur).


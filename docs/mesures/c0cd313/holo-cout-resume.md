# Mesures d’hologramme (chemin d’export réel, N = 2) · commit c0cd313451f8de90058d32013f70b3266dc343c9

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-016-registre-etat-drapeaux | 51.6 | 36.4 | 36.8 | 14.7 | 2 | 2 | 14 | 12 |
| 2 | cpu-042-smt-threads | 34.6 | 19.2 | 19.7 | 14.3 | 2 | 2 | 17 | 21 |
| 3 | cpu-093-identify-linux-cpu | 34.3 | 22.4 | 22.7 | 12.5 | 2 | 2 | 8 | 10 |
| 4 | cpu-067-nvme-dma | 33.7 | 23.4 | 23.8 | 11.0 | 2 | 2 | 11 | 12 |
| 5 | cpu-095-cpu-100-percent | 33.6 | 21.0 | 21.3 | 12.7 | 2 | 2 | 14 | 12 |
| 6 | cpu-066-integrated-discrete-gpu | 33.5 | 17.7 | 18.5 | 10.9 | 2 | 2 | 11 | 11 |
| 7 | cpu-084-case-airflow-noise | 33.3 | 18.9 | 19.2 | 15.8 | 2 | 2 | 10 | 10 |
| 8 | cpu-032-l1-data-cache | 33.2 | 20.6 | 21.0 | 12.4 | 2 | 2 | 21 | 20 |
| 9 | cpu-039-mesi-coherence | 33.2 | 21.6 | 21.9 | 10.9 | 2 | 2 | 32 | 34 |
| 10 | cpu-078-resource-bottleneck | 33.1 | 19.7 | 20.1 | 12.8 | 2 | 2 | 12 | 13 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 15.0 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.6 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 3.2 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.7 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 15.5 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.04, filtres r=0.15, flou r=0.15, degrades r=0.00, keyframes r=-0.16, chemins r=-0.16, textes r=0.15.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 98 sur 100, total 20.5 ms (rafraîchissement 6.0, enregistrement 6.4, rastérisation 14.7) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 77 sur 100, total 24.1 ms (rafraîchissement 13.8, enregistrement 14.1, rastérisation 10.1) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 2.3 ms, maximal 37.4 ms par hologramme.
- passage 2 → 3 : écart médian 2.2 ms, maximal 34.3 ms par hologramme.
- passage 3 → 4 : écart médian 2.9 ms, maximal 28.3 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 4.1 ms, maximale 38.5 ms (cpu-016-registre-etat-drapeaux).


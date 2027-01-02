# Mesures d’hologramme (chemin d’export réel, N = 2) · commit 7b96a451c69c614790c5400046274f052bd4b433

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-042-smt-threads | 21.8 | 12.3 | 12.5 | 10.1 | 2 | 2 | 17 | 21 |
| 2 | cpu-039-mesi-coherence | 21.7 | 10.0 | 10.1 | 10.6 | 2 | 2 | 32 | 34 |
| 3 | cpu-057-intel-core-amd-ryzen | 21.6 | 9.8 | 9.9 | 11.1 | 2 | 2 | 16 | 17 |
| 4 | cpu-093-identify-linux-cpu | 21.2 | 12.2 | 12.2 | 10.1 | 2 | 2 | 8 | 10 |
| 5 | cpu-067-nvme-dma | 21.1 | 11.7 | 11.8 | 9.6 | 2 | 2 | 11 | 12 |
| 6 | cpu-084-case-airflow-noise | 20.8 | 10.3 | 10.4 | 9.8 | 2 | 2 | 10 | 10 |
| 7 | cpu-001-system-overview | 20.0 | 10.2 | 10.5 | 9.5 | 2 | 2 | 22 | 28 |
| 8 | cpu-095-cpu-100-percent | 20.0 | 9.9 | 9.9 | 10.5 | 2 | 2 | 14 | 12 |
| 9 | cpu-068-socket-chipset-bios | 20.0 | 10.2 | 10.3 | 10.6 | 2 | 2 | 10 | 14 |
| 10 | cpu-032-l1-data-cache | 19.9 | 10.1 | 10.2 | 9.7 | 2 | 2 | 21 | 20 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 16.1 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.8 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 5.3 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.6 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 17.8 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.14, filtres r=0.20, flou r=0.20, degrades r=0.04, keyframes r=-0.14, chemins r=-0.21, textes r=0.12.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 99 sur 100, total 13.5 ms (rafraîchissement 3.3, enregistrement 3.4, rastérisation 10.1) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 21 sur 100, total 18.5 ms (rafraîchissement 7.7, enregistrement 7.8, rastérisation 10.7) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 1.7 ms, maximal 18.4 ms par hologramme.
- passage 2 → 3 : écart médian 1.8 ms, maximal 16.1 ms par hologramme.
- passage 3 → 4 : écart médian 1.7 ms, maximal 9.7 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 3.0 ms, maximale 16.1 ms (cpu-005-contacts-pga-lga).


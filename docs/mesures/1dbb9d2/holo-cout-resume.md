# Mesures d’hologramme (chemin d’export réel, N = 2) · commit 1dbb9d29ccf2656655954bea59e3e672acee5414

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-095-cpu-100-percent | 35.0 | 24.7 | 24.8 | 11.1 | 2 | 2 | 14 | 12 |
| 2 | cpu-067-nvme-dma | 34.7 | 22.5 | 22.7 | 12.0 | 2 | 2 | 11 | 12 |
| 3 | cpu-093-identify-linux-cpu | 32.3 | 22.5 | 22.6 | 10.5 | 2 | 2 | 8 | 10 |
| 4 | cpu-037-ensembles-voies-tags | 31.2 | 20.3 | 20.5 | 10.7 | 2 | 2 | 8 | 10 |
| 5 | cpu-032-l1-data-cache | 30.2 | 17.8 | 17.9 | 12.2 | 2 | 2 | 21 | 20 |
| 6 | cpu-084-case-airflow-noise | 29.9 | 18.0 | 18.1 | 11.8 | 2 | 2 | 10 | 10 |
| 7 | cpu-058-apple-silicon-soc | 29.7 | 18.4 | 18.5 | 12.1 | 2 | 2 | 27 | 22 |
| 8 | cpu-082-thermal-paste-contact | 29.6 | 18.8 | 19.0 | 10.6 | 2 | 2 | 10 | 10 |
| 9 | cpu-066-integrated-discrete-gpu | 29.5 | 18.3 | 18.5 | 11.5 | 2 | 2 | 11 | 11 |
| 10 | cpu-078-resource-bottleneck | 29.3 | 18.8 | 19.0 | 11.1 | 2 | 2 | 12 | 13 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 13.2 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.2 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 1.7 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.9 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 13.0 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.03, filtres r=0.37, flou r=0.37, degrades r=-0.03, keyframes r=-0.20, chemins r=-0.21, textes r=0.20.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 100 sur 100, total 10.0 ms (rafraîchissement 5.5, enregistrement 5.6, rastérisation 4.3) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 89 sur 100, total 20.0 ms (rafraîchissement 11.7, enregistrement 11.9, rastérisation 8.6) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 1.7 ms, maximal 62.1 ms par hologramme.
- passage 2 → 3 : écart médian 2.3 ms, maximal 20.2 ms par hologramme.
- passage 3 → 4 : écart médian 2.8 ms, maximal 14.3 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 3.8 ms, maximale 24.1 ms (cpu-073-turbo-boost).


# Mesures d’hologramme (chemin d’export réel, N = 2) · commit 95f70b02afefdb1702fd96b283ca6a280c2c60f3

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-093-identify-linux-cpu | 30.0 | 17.3 | 17.5 | 12.7 | 2 | 2 | 8 | 10 |
| 2 | cpu-037-ensembles-voies-tags | 28.3 | 15.0 | 15.2 | 12.8 | 2 | 2 | 8 | 10 |
| 3 | cpu-067-nvme-dma | 28.0 | 14.7 | 14.9 | 11.9 | 2 | 2 | 11 | 12 |
| 4 | cpu-078-resource-bottleneck | 27.6 | 16.7 | 16.9 | 10.3 | 2 | 2 | 12 | 13 |
| 5 | cpu-100-classical-quantum-processor | 27.3 | 14.7 | 14.9 | 12.4 | 2 | 2 | 14 | 14 |
| 6 | cpu-084-case-airflow-noise | 27.3 | 15.0 | 15.3 | 13.3 | 2 | 2 | 10 | 10 |
| 7 | cpu-097-bent-pins-socket-damage | 27.1 | 13.0 | 13.2 | 13.9 | 2 | 2 | 13 | 18 |
| 8 | cpu-001-system-overview | 27.0 | 12.9 | 14.0 | 14.1 | 2 | 2 | 22 | 28 |
| 9 | cpu-015-registres-generaux | 26.7 | 13.3 | 13.5 | 12.7 | 2 | 2 | 20 | 24 |
| 10 | cpu-095-cpu-100-percent | 26.7 | 14.3 | 14.5 | 12.2 | 2 | 2 | 14 | 12 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 13.2 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.2 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 2.7 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.9 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 15.1 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=-0.01, filtres r=0.21, flou r=0.21, degrades r=-0.14, keyframes r=-0.31, chemins r=-0.27, textes r=0.27.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 98 sur 100, total 16.6 ms (rafraîchissement 4.4, enregistrement 4.7, rastérisation 11.2) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 99 sur 100, total 16.4 ms (rafraîchissement 9.3, enregistrement 9.5, rastérisation 5.9) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 1.8 ms, maximal 11.0 ms par hologramme.
- passage 2 → 3 : écart médian 2.2 ms, maximal 15.0 ms par hologramme.
- passage 3 → 4 : écart médian 2.1 ms, maximal 13.9 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 3.6 ms, maximale 15.0 ms (cpu-086-thermal-sensor-limit).


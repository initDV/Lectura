# Mesures d’hologramme (chemin d’export réel, N = 2) · commit 2a981146e0950bef0e365ac122622c2a1573f3e3

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-049-atomiques-barrieres-memoire | 22.3 | 7.9 | 8.0 | 14.3 | 2 | 2 | 22 | 16 |
| 2 | cpu-085-aio-liquid-loop | 22.1 | 9.7 | 9.9 | 11.0 | 2 | 2 | 11 | 13 |
| 3 | cpu-095-cpu-100-percent | 21.5 | 12.4 | 12.5 | 9.0 | 2 | 2 | 14 | 12 |
| 4 | cpu-015-registres-generaux | 21.1 | 11.8 | 12.0 | 8.5 | 2 | 2 | 20 | 24 |
| 5 | cpu-084-case-airflow-noise | 20.7 | 11.8 | 11.9 | 8.8 | 2 | 2 | 10 | 10 |
| 6 | cpu-063-pcie-cpu-lanes | 20.3 | 11.4 | 11.5 | 8.9 | 2 | 2 | 11 | 13 |
| 7 | cpu-056-extensions-vectorielles | 20.0 | 10.8 | 10.9 | 8.9 | 2 | 2 | 8 | 11 |
| 8 | cpu-093-identify-linux-cpu | 19.7 | 10.7 | 10.8 | 8.9 | 2 | 2 | 8 | 10 |
| 9 | cpu-042-smt-threads | 19.2 | 9.3 | 9.4 | 11.3 | 2 | 2 | 17 | 21 |
| 10 | cpu-037-ensembles-voies-tags | 18.9 | 10.1 | 10.2 | 8.8 | 2 | 2 | 8 | 10 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 12.9 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.6 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 1.7 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.9 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 14.0 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.09, filtres r=0.15, flou r=0.15, degrades r=0.02, keyframes r=-0.13, chemins r=-0.16, textes r=0.27.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 96 sur 100, total 12.7 ms (rafraîchissement 3.1, enregistrement 3.2, rastérisation 8.6) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 55 sur 100, total 15.9 ms (rafraîchissement 6.6, enregistrement 6.7, rastérisation 9.2) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 1.7 ms, maximal 31.3 ms par hologramme.
- passage 2 → 3 : écart médian 1.6 ms, maximal 17.6 ms par hologramme.
- passage 3 → 4 : écart médian 1.5 ms, maximal 16.9 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 2.8 ms, maximale 17.6 ms (cpu-083-heatpipes-heatsink).


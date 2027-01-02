# Mesures d’hologramme (chemin d’export réel, N = 2) · commit 41f400e0f542ffd77a924c6246087551e5ab6d9e

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-093-identify-linux-cpu | 30.0 | 17.8 | 18.0 | 12.7 | 2 | 2 | 8 | 10 |
| 2 | cpu-037-ensembles-voies-tags | 27.8 | 14.7 | 14.9 | 12.3 | 2 | 2 | 8 | 10 |
| 3 | cpu-032-l1-data-cache | 27.7 | 15.5 | 15.8 | 13.4 | 2 | 2 | 21 | 20 |
| 4 | cpu-084-case-airflow-noise | 27.4 | 13.8 | 14.0 | 12.6 | 2 | 2 | 10 | 10 |
| 5 | cpu-039-mesi-coherence | 27.0 | 15.3 | 15.5 | 12.1 | 2 | 2 | 32 | 34 |
| 6 | cpu-095-cpu-100-percent | 26.9 | 14.9 | 15.1 | 12.5 | 2 | 2 | 14 | 12 |
| 7 | cpu-063-pcie-cpu-lanes | 26.9 | 15.8 | 16.1 | 9.7 | 2 | 2 | 11 | 13 |
| 8 | cpu-056-extensions-vectorielles | 26.6 | 13.6 | 13.8 | 13.1 | 2 | 2 | 8 | 11 |
| 9 | cpu-042-smt-threads | 26.4 | 12.7 | 13.0 | 13.6 | 2 | 2 | 17 | 21 |
| 10 | cpu-090-install-remove-socket | 26.1 | 12.8 | 13.0 | 13.2 | 2 | 2 | 10 | 14 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 13.9 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.6 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 2.7 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.7 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 15.5 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.04, filtres r=0.10, flou r=0.10, degrades r=-0.09, keyframes r=-0.20, chemins r=-0.24, textes r=0.18.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 85 sur 100, total 19.7 ms (rafraîchissement 4.7, enregistrement 5.0, rastérisation 13.9) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 65 sur 100, total 21.7 ms (rafraîchissement 8.3, enregistrement 8.5, rastérisation 13.1) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 2.4 ms, maximal 25.4 ms par hologramme.
- passage 2 → 3 : écart médian 2.0 ms, maximal 13.0 ms par hologramme.
- passage 3 → 4 : écart médian 1.9 ms, maximal 19.9 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 3.4 ms, maximale 19.9 ms (cpu-035-cache-miss-isometrique).


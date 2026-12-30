# Mesures d’hologramme (chemin d’export réel, N = 2) · commit 15668ee46ec8486929213457ffec8d35a939b931

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-093-identify-linux-cpu | 24.3 | 14.6 | 14.8 | 9.2 | 2 | 2 | 8 | 10 |
| 2 | cpu-078-resource-bottleneck | 21.0 | 11.9 | 12.0 | 8.8 | 2 | 2 | 12 | 13 |
| 3 | cpu-095-cpu-100-percent | 20.9 | 11.8 | 11.9 | 8.9 | 2 | 2 | 14 | 12 |
| 4 | cpu-032-l1-data-cache | 20.0 | 11.7 | 11.8 | 8.8 | 2 | 2 | 21 | 20 |
| 5 | cpu-056-extensions-vectorielles | 19.9 | 10.7 | 10.8 | 9.1 | 2 | 2 | 8 | 11 |
| 6 | cpu-042-smt-threads | 19.9 | 10.7 | 11.0 | 8.9 | 2 | 2 | 17 | 21 |
| 7 | cpu-029-branch-prediction | 19.8 | 9.7 | 9.9 | 8.9 | 2 | 2 | 14 | 19 |
| 8 | cpu-098-spectre-speculative-execution | 19.5 | 10.6 | 10.8 | 8.7 | 2 | 2 | 9 | 14 |
| 9 | cpu-050-numa-sockets-memoire | 19.4 | 9.9 | 10.0 | 9.3 | 2 | 2 | 21 | 17 |
| 10 | cpu-037-ensembles-voies-tags | 19.3 | 9.9 | 10.0 | 9.1 | 2 | 2 | 8 | 10 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 13.2 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.6 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 3.2 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.7 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 14.7 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.04, filtres r=0.20, flou r=0.20, degrades r=-0.07, keyframes r=-0.17, chemins r=-0.16, textes r=0.17.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 100 sur 100, total 11.8 ms (rafraîchissement 3.0, enregistrement 3.1, rastérisation 8.0) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 68 sur 100, total 15.0 ms (rafraîchissement 6.3, enregistrement 6.4, rastérisation 8.7) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 1.8 ms, maximal 18.5 ms par hologramme.
- passage 2 → 3 : écart médian 1.4 ms, maximal 22.3 ms par hologramme.
- passage 3 → 4 : écart médian 1.7 ms, maximal 22.1 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 2.6 ms, maximale 22.3 ms (cpu-021-recuperation-instruction).


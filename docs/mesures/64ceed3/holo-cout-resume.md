# Mesures d’hologramme (chemin d’export réel, N = 2) · commit 64ceed3ae7802f3dc7d3e1d0203bdbf83c6360e7

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-093-identify-linux-cpu | 23.6 | 13.1 | 13.2 | 10.3 | 2 | 2 | 8 | 10 |
| 2 | cpu-069-vrm-eps-power | 23.1 | 12.7 | 12.8 | 10.4 | 2 | 2 | 12 | 12 |
| 3 | cpu-021-recuperation-instruction | 23.0 | 9.0 | 9.1 | 12.9 | 2 | 2 | 22 | 17 |
| 4 | cpu-039-mesi-coherence | 22.2 | 11.8 | 11.9 | 10.2 | 2 | 2 | 32 | 34 |
| 5 | cpu-044-topologie-coeurs-clusters | 21.4 | 11.2 | 11.4 | 10.0 | 2 | 2 | 31 | 23 |
| 6 | cpu-046-affinite-cpu-cpuset | 21.2 | 9.9 | 10.0 | 10.7 | 2 | 2 | 22 | 17 |
| 7 | cpu-090-install-remove-socket | 21.2 | 10.9 | 11.0 | 9.9 | 2 | 2 | 10 | 14 |
| 8 | cpu-032-l1-data-cache | 21.1 | 10.9 | 11.0 | 10.2 | 2 | 2 | 21 | 20 |
| 9 | cpu-054-riscv-base-extensions | 21.1 | 9.6 | 9.7 | 9.2 | 2 | 2 | 14 | 14 |
| 10 | cpu-095-cpu-100-percent | 20.9 | 11.0 | 11.1 | 9.8 | 2 | 2 | 14 | 12 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 18.6 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.4 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 4.8 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.7 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 17.3 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.13, filtres r=0.14, flou r=0.14, degrades r=0.14, keyframes r=-0.14, chemins r=-0.07, textes r=0.20.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 91 sur 100, total 14.5 ms (rafraîchissement 3.4, enregistrement 3.5, rastérisation 11.6) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 61 sur 100, total 17.3 ms (rafraîchissement 7.7, enregistrement 7.8, rastérisation 9.5) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 2.4 ms, maximal 13.6 ms par hologramme.
- passage 2 → 3 : écart médian 2.4 ms, maximal 22.3 ms par hologramme.
- passage 3 → 4 : écart médian 1.8 ms, maximal 22.5 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 3.7 ms, maximale 22.5 ms (cpu-002-package-isometrique).


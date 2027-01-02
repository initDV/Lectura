# Mesures d’hologramme (chemin d’export réel, N = 2) · commit a911776004058c2716fbf15fa703bb6ee56ea9fb

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-050-numa-sockets-memoire | 26.8 | 11.2 | 11.4 | 15.4 | 2 | 2 | 21 | 17 |
| 2 | cpu-001-system-overview | 24.3 | 13.1 | 14.0 | 8.3 | 2 | 2 | 22 | 28 |
| 3 | cpu-078-resource-bottleneck | 22.8 | 12.9 | 13.1 | 9.7 | 2 | 2 | 12 | 13 |
| 4 | cpu-069-vrm-eps-power | 22.7 | 10.3 | 10.4 | 12.4 | 2 | 2 | 12 | 12 |
| 5 | cpu-055-risc-cisc | 22.4 | 9.2 | 9.3 | 13.1 | 2 | 2 | 15 | 15 |
| 6 | cpu-067-nvme-dma | 22.0 | 12.2 | 12.3 | 9.7 | 2 | 2 | 11 | 12 |
| 7 | cpu-077-amdahl-parallel-speedup | 21.7 | 11.5 | 11.6 | 10.1 | 2 | 2 | 6 | 8 |
| 8 | cpu-090-install-remove-socket | 21.7 | 11.9 | 12.1 | 11.3 | 2 | 2 | 10 | 14 |
| 9 | cpu-056-extensions-vectorielles | 21.5 | 10.2 | 10.3 | 10.6 | 2 | 2 | 8 | 11 |
| 10 | cpu-095-cpu-100-percent | 21.3 | 13.1 | 13.2 | 8.6 | 2 | 2 | 14 | 12 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 13.1 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.2 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 3.5 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.9 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 14.2 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.05, filtres r=0.17, flou r=0.17, degrades r=0.03, keyframes r=-0.11, chemins r=-0.12, textes r=0.18.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 97 sur 100, total 14.2 ms (rafraîchissement 3.8, enregistrement 3.9, rastérisation 10.6) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 61 sur 100, total 17.7 ms (rafraîchissement 7.0, enregistrement 7.1, rastérisation 10.5) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 1.9 ms, maximal 20.9 ms par hologramme.
- passage 2 → 3 : écart médian 2.4 ms, maximal 32.0 ms par hologramme.
- passage 3 → 4 : écart médian 2.6 ms, maximal 31.0 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 4.1 ms, maximale 32.0 ms (cpu-082-thermal-paste-contact).


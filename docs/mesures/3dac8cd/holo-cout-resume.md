# Mesures d’hologramme (chemin d’export réel, N = 2) · commit 3dac8cdc9d9c7f096dffa7c24894fb3956cbb7e4

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-045-ordonnanceur-migration-thread | 22.3 | 10.8 | 11.0 | 9.7 | 2 | 2 | 21 | 16 |
| 2 | cpu-032-l1-data-cache | 22.3 | 12.6 | 12.7 | 9.8 | 2 | 2 | 21 | 20 |
| 3 | cpu-078-resource-bottleneck | 22.3 | 11.2 | 11.3 | 9.0 | 2 | 2 | 12 | 13 |
| 4 | cpu-054-riscv-base-extensions | 22.0 | 12.2 | 12.3 | 9.9 | 2 | 2 | 14 | 14 |
| 5 | cpu-067-nvme-dma | 21.3 | 12.7 | 12.8 | 8.9 | 2 | 2 | 11 | 12 |
| 6 | cpu-095-cpu-100-percent | 21.1 | 11.8 | 11.8 | 9.2 | 2 | 2 | 14 | 12 |
| 7 | cpu-039-mesi-coherence | 20.6 | 11.8 | 11.9 | 9.8 | 2 | 2 | 32 | 34 |
| 8 | cpu-085-aio-liquid-loop | 20.6 | 11.1 | 11.2 | 8.5 | 2 | 2 | 11 | 13 |
| 9 | cpu-016-registre-etat-drapeaux | 20.5 | 8.5 | 8.6 | 11.8 | 2 | 2 | 14 | 12 |
| 10 | cpu-059-snapdragon-soc-mobile | 20.4 | 11.0 | 11.1 | 9.7 | 2 | 2 | 16 | 15 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 16.6 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.4 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 4.1 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.7 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 16.1 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.07, filtres r=0.27, flou r=0.27, degrades r=0.03, keyframes r=-0.22, chemins r=-0.12, textes r=0.17.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 99 sur 100, total 10.8 ms (rafraîchissement 3.0, enregistrement 3.1, rastérisation 7.8) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 34 sur 100, total 18.2 ms (rafraîchissement 8.1, enregistrement 8.2, rastérisation 9.9) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 1.9 ms, maximal 37.1 ms par hologramme.
- passage 2 → 3 : écart médian 2.2 ms, maximal 26.3 ms par hologramme.
- passage 3 → 4 : écart médian 2.0 ms, maximal 25.6 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 3.5 ms, maximale 26.3 ms (cpu-056-extensions-vectorielles).


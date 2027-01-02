# Mesures d’hologramme (chemin d’export réel, N = 2) · commit 71bf2bf3f70403a4ac8b7425ceb65c596fb23f6e

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-026-conflit-structurel | 24.8 | 9.6 | 9.8 | 14.0 | 2 | 2 | 18 | 16 |
| 2 | cpu-093-identify-linux-cpu | 24.0 | 13.4 | 13.5 | 9.8 | 2 | 2 | 8 | 10 |
| 3 | cpu-077-amdahl-parallel-speedup | 22.2 | 11.2 | 11.4 | 10.8 | 2 | 2 | 6 | 8 |
| 4 | cpu-083-heatpipes-heatsink | 22.0 | 9.5 | 9.7 | 11.9 | 2 | 2 | 7 | 11 |
| 5 | cpu-039-mesi-coherence | 21.9 | 12.7 | 12.9 | 9.0 | 2 | 2 | 32 | 34 |
| 6 | cpu-095-cpu-100-percent | 21.8 | 13.2 | 13.4 | 9.5 | 2 | 2 | 14 | 12 |
| 7 | cpu-078-resource-bottleneck | 21.5 | 11.7 | 11.8 | 11.4 | 2 | 2 | 12 | 13 |
| 8 | cpu-091-read-cpu-name-specs | 21.1 | 7.4 | 7.6 | 10.9 | 2 | 2 | 9 | 8 |
| 9 | cpu-084-case-airflow-noise | 21.0 | 10.7 | 10.8 | 10.2 | 2 | 2 | 10 | 10 |
| 10 | cpu-032-l1-data-cache | 20.5 | 9.4 | 9.5 | 9.6 | 2 | 2 | 21 | 20 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 13.7 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.4 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 2.7 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.8 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 14.2 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=-0.06, filtres r=0.09, flou r=0.09, degrades r=-0.13, keyframes r=-0.19, chemins r=-0.22, textes r=0.21.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 82 sur 100, total 15.1 ms (rafraîchissement 3.4, enregistrement 3.5, rastérisation 11.3) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 85 sur 100, total 14.6 ms (rafraîchissement 6.4, enregistrement 6.5, rastérisation 7.6) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 1.8 ms, maximal 21.6 ms par hologramme.
- passage 2 → 3 : écart médian 1.9 ms, maximal 14.0 ms par hologramme.
- passage 3 → 4 : écart médian 1.8 ms, maximal 12.8 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 3.5 ms, maximale 14.0 ms (cpu-022-decodage-microcode).


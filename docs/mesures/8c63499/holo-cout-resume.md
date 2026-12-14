# Mesures d’hologramme (chemin d’export réel, N = 2) · commit 8c63499383ff0690cbcdbb26f036ffe581405b41

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-046-affinite-cpu-cpuset | 43.3 | 27.5 | 27.7 | 18.3 | 2 | 2 | 22 | 17 |
| 2 | cpu-093-identify-linux-cpu | 32.8 | 22.0 | 22.2 | 10.3 | 2 | 2 | 8 | 10 |
| 3 | cpu-039-mesi-coherence | 32.1 | 21.5 | 21.6 | 11.4 | 2 | 2 | 32 | 34 |
| 4 | cpu-032-l1-data-cache | 31.3 | 20.0 | 20.2 | 11.5 | 2 | 2 | 21 | 20 |
| 5 | cpu-081-die-ihs-heatsink-path | 31.1 | 19.3 | 19.7 | 11.4 | 2 | 2 | 19 | 15 |
| 6 | cpu-078-resource-bottleneck | 30.4 | 18.8 | 18.9 | 11.5 | 2 | 2 | 12 | 13 |
| 7 | cpu-095-cpu-100-percent | 30.3 | 18.3 | 18.5 | 11.6 | 2 | 2 | 14 | 12 |
| 8 | cpu-058-apple-silicon-soc | 30.2 | 18.6 | 18.8 | 12.0 | 2 | 2 | 27 | 22 |
| 9 | cpu-084-case-airflow-noise | 30.2 | 18.0 | 18.2 | 10.7 | 2 | 2 | 10 | 10 |
| 10 | cpu-073-turbo-boost | 30.1 | 18.4 | 18.6 | 11.6 | 2 | 2 | 15 | 15 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 18.0 dans le top 10, 15.4 sur les cent.
- @keyframes : moyenne 2.6 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 4.4 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.8 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 16.8 dans le top 10, 15.0 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.05, filtres r=nan, flou r=nan, degrades r=-0.00, keyframes r=-0.17, chemins r=-0.19, textes r=0.21.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 74 sur 100, total 22.5 ms (rafraîchissement 10.5, enregistrement 10.6, rastérisation 12.0) ; 17 Ko, 2 filtres, 20 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 65 sur 100, total 23.4 ms (rafraîchissement 12.0, enregistrement 12.1, rastérisation 12.1) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 2.7 ms, maximal 68.1 ms par hologramme.
- passage 2 → 3 : écart médian 2.2 ms, maximal 49.9 ms par hologramme.
- passage 3 → 4 : écart médian 2.2 ms, maximal 15.1 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 3.7 ms, maximale 60.4 ms (cpu-046-affinite-cpu-cpuset).


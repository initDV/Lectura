# Mesures d’hologramme (chemin d’export réel, N = 2) · commit a9605aa6f29305f4447bb463f35f669036e595ea

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-093-identify-linux-cpu | 36.4 | 22.9 | 23.2 | 12.6 | 2 | 2 | 8 | 10 |
| 2 | cpu-029-branch-prediction | 34.0 | 19.8 | 20.3 | 9.9 | 2 | 2 | 14 | 19 |
| 3 | cpu-075-latency-throughput | 33.5 | 18.8 | 19.2 | 14.1 | 2 | 2 | 15 | 10 |
| 4 | cpu-032-l1-data-cache | 33.5 | 22.9 | 23.2 | 10.9 | 2 | 2 | 21 | 20 |
| 5 | cpu-039-mesi-coherence | 32.7 | 21.4 | 21.6 | 12.4 | 2 | 2 | 32 | 34 |
| 6 | cpu-095-cpu-100-percent | 32.4 | 20.0 | 20.2 | 12.2 | 2 | 2 | 14 | 12 |
| 7 | cpu-070-reset-vector-post | 32.2 | 19.1 | 19.5 | 12.4 | 2 | 2 | 11 | 11 |
| 8 | cpu-084-case-airflow-noise | 31.9 | 20.2 | 20.4 | 12.6 | 2 | 2 | 10 | 10 |
| 9 | cpu-037-ensembles-voies-tags | 31.1 | 19.2 | 19.6 | 11.1 | 2 | 2 | 8 | 10 |
| 10 | cpu-058-apple-silicon-soc | 30.9 | 17.9 | 18.2 | 10.1 | 2 | 2 | 27 | 22 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 16.0 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.6 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 3.7 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.7 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 15.8 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.08, filtres r=0.15, flou r=0.15, degrades r=0.04, keyframes r=-0.22, chemins r=-0.11, textes r=0.24.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 96 sur 100, total 21.2 ms (rafraîchissement 5.4, enregistrement 5.8, rastérisation 15.2) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 85 sur 100, total 23.4 ms (rafraîchissement 12.7, enregistrement 13.0, rastérisation 10.4) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 1.9 ms, maximal 20.6 ms par hologramme.
- passage 2 → 3 : écart médian 2.4 ms, maximal 38.3 ms par hologramme.
- passage 3 → 4 : écart médian 2.5 ms, maximal 40.8 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 4.4 ms, maximale 40.8 ms (cpu-024-cycle-instruction).


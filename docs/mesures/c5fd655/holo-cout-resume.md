# Mesures d’hologramme (chemin d’export réel, N = 2) · commit c5fd655965ad613ed5bef6311085531024f5379f

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-093-identify-linux-cpu | 29.4 | 16.9 | 17.1 | 13.1 | 2 | 2 | 8 | 10 |
| 2 | cpu-019-simd-lanes | 29.4 | 12.7 | 12.9 | 11.9 | 2 | 2 | 13 | 18 |
| 3 | cpu-100-classical-quantum-processor | 28.2 | 15.1 | 15.3 | 12.9 | 2 | 2 | 14 | 14 |
| 4 | cpu-037-ensembles-voies-tags | 28.0 | 13.9 | 14.1 | 13.7 | 2 | 2 | 8 | 10 |
| 5 | cpu-039-mesi-coherence | 27.5 | 15.4 | 15.6 | 13.6 | 2 | 2 | 32 | 34 |
| 6 | cpu-095-cpu-100-percent | 26.5 | 15.3 | 15.5 | 10.2 | 2 | 2 | 14 | 12 |
| 7 | cpu-029-branch-prediction | 26.4 | 12.4 | 12.7 | 13.7 | 2 | 2 | 14 | 19 |
| 8 | cpu-084-case-airflow-noise | 26.1 | 13.5 | 13.7 | 10.6 | 2 | 2 | 10 | 10 |
| 9 | cpu-090-install-remove-socket | 26.0 | 11.9 | 12.0 | 13.4 | 2 | 2 | 10 | 14 |
| 10 | cpu-067-nvme-dma | 25.9 | 12.6 | 12.7 | 13.4 | 2 | 2 | 11 | 12 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 13.4 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.6 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 3.5 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.7 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 15.3 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.02, filtres r=0.21, flou r=0.21, degrades r=-0.06, keyframes r=-0.11, chemins r=-0.15, textes r=0.13.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 97 sur 100, total 15.7 ms (rafraîchissement 4.4, enregistrement 4.6, rastérisation 11.0) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 52 sur 100, total 22.1 ms (rafraîchissement 9.1, enregistrement 9.4, rastérisation 12.8) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 2.3 ms, maximal 41.3 ms par hologramme.
- passage 2 → 3 : écart médian 2.1 ms, maximal 12.6 ms par hologramme.
- passage 3 → 4 : écart médian 2.1 ms, maximal 35.7 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 3.8 ms, maximale 40.2 ms (cpu-029-branch-prediction).


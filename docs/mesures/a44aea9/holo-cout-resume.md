# Mesures d’hologramme (chemin d’export réel, N = 2) · commit a44aea9673cd5806c319396733a22744e9960fd7

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-093-identify-linux-cpu | 30.7 | 19.2 | 19.5 | 11.2 | 2 | 2 | 8 | 10 |
| 2 | cpu-039-mesi-coherence | 28.7 | 15.4 | 15.6 | 13.0 | 2 | 2 | 32 | 34 |
| 3 | cpu-095-cpu-100-percent | 28.7 | 14.3 | 14.5 | 12.9 | 2 | 2 | 14 | 12 |
| 4 | cpu-100-classical-quantum-processor | 28.0 | 15.5 | 15.8 | 11.5 | 2 | 2 | 14 | 14 |
| 5 | cpu-075-latency-throughput | 27.4 | 13.8 | 14.1 | 13.7 | 2 | 2 | 15 | 10 |
| 6 | cpu-037-ensembles-voies-tags | 27.4 | 13.9 | 14.2 | 13.2 | 2 | 2 | 8 | 10 |
| 7 | cpu-067-nvme-dma | 27.4 | 15.2 | 15.4 | 12.0 | 2 | 2 | 11 | 12 |
| 8 | cpu-046-affinite-cpu-cpuset | 27.3 | 19.3 | 19.5 | 12.9 | 2 | 2 | 22 | 17 |
| 9 | cpu-056-extensions-vectorielles | 27.0 | 13.9 | 14.2 | 12.9 | 2 | 2 | 8 | 11 |
| 10 | cpu-001-system-overview | 26.9 | 13.5 | 14.2 | 12.2 | 2 | 2 | 22 | 28 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 15.4 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.4 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 4.0 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.8 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 15.8 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.01, filtres r=0.13, flou r=0.13, degrades r=-0.09, keyframes r=-0.33, chemins r=-0.26, textes r=0.32.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 90 sur 100, total 18.9 ms (rafraîchissement 4.8, enregistrement 5.0, rastérisation 13.8) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 89 sur 100, total 19.0 ms (rafraîchissement 8.7, enregistrement 9.0, rastérisation 11.4) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 2.1 ms, maximal 16.5 ms par hologramme.
- passage 2 → 3 : écart médian 2.3 ms, maximal 14.4 ms par hologramme.
- passage 3 → 4 : écart médian 2.2 ms, maximal 15.5 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 3.9 ms, maximale 15.5 ms (cpu-051-isa-microarchitecture).


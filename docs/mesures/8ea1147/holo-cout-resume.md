# Mesures d’hologramme (chemin d’export réel, N = 2) · commit 8ea1147575aba3a4380d596c517870c637865313

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-093-identify-linux-cpu | 30.0 | 17.0 | 17.4 | 12.3 | 2 | 2 | 8 | 10 |
| 2 | cpu-095-cpu-100-percent | 29.5 | 15.2 | 15.4 | 13.7 | 2 | 2 | 14 | 12 |
| 3 | cpu-032-l1-data-cache | 28.8 | 15.7 | 15.9 | 13.6 | 2 | 2 | 21 | 20 |
| 4 | cpu-100-classical-quantum-processor | 28.5 | 14.8 | 15.0 | 13.2 | 2 | 2 | 14 | 14 |
| 5 | cpu-067-nvme-dma | 27.7 | 13.3 | 13.5 | 14.2 | 2 | 2 | 11 | 12 |
| 6 | cpu-061-bus-address-data-control | 27.4 | 13.7 | 13.9 | 13.5 | 2 | 2 | 9 | 12 |
| 7 | cpu-039-mesi-coherence | 27.3 | 16.0 | 16.3 | 11.6 | 2 | 2 | 32 | 34 |
| 8 | cpu-078-resource-bottleneck | 27.1 | 14.2 | 14.5 | 11.4 | 2 | 2 | 12 | 13 |
| 9 | cpu-090-install-remove-socket | 26.9 | 13.1 | 13.4 | 13.3 | 2 | 2 | 10 | 14 |
| 10 | cpu-037-ensembles-voies-tags | 26.9 | 14.7 | 14.9 | 12.5 | 2 | 2 | 8 | 10 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 13.9 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.4 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 1.9 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.8 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 15.1 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.07, filtres r=0.22, flou r=0.22, degrades r=-0.03, keyframes r=-0.09, chemins r=-0.23, textes r=0.15.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 99 sur 100, total 16.1 ms (rafraîchissement 4.7, enregistrement 5.0, rastérisation 11.0) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 53 sur 100, total 22.6 ms (rafraîchissement 9.2, enregistrement 9.5, rastérisation 13.6) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 2.4 ms, maximal 33.0 ms par hologramme.
- passage 2 → 3 : écart médian 1.5 ms, maximal 23.8 ms par hologramme.
- passage 3 → 4 : écart médian 2.1 ms, maximal 23.7 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 2.9 ms, maximale 23.8 ms (cpu-018-unite-flottante).


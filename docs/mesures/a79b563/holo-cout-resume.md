# Mesures d’hologramme (chemin d’export réel, N = 2) · commit a79b5632edcc1e290842b7daf4c2433a1acd5c8a

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-095-cpu-100-percent | 32.6 | 16.4 | 16.6 | 12.2 | 2 | 2 | 14 | 12 |
| 2 | cpu-093-identify-linux-cpu | 30.4 | 17.5 | 17.8 | 12.6 | 2 | 2 | 8 | 10 |
| 3 | cpu-015-registres-generaux | 29.3 | 16.1 | 16.4 | 13.4 | 2 | 2 | 20 | 24 |
| 4 | cpu-032-l1-data-cache | 28.8 | 16.8 | 17.2 | 12.3 | 2 | 2 | 21 | 20 |
| 5 | cpu-039-mesi-coherence | 27.5 | 14.7 | 15.0 | 12.9 | 2 | 2 | 32 | 34 |
| 6 | cpu-083-heatpipes-heatsink | 27.3 | 10.9 | 11.3 | 16.1 | 2 | 2 | 7 | 11 |
| 7 | cpu-042-smt-threads | 27.3 | 14.4 | 14.7 | 13.1 | 2 | 2 | 17 | 21 |
| 8 | cpu-061-bus-address-data-control | 27.1 | 13.3 | 13.5 | 13.5 | 2 | 2 | 9 | 12 |
| 9 | cpu-067-nvme-dma | 26.9 | 14.9 | 15.2 | 11.8 | 2 | 2 | 11 | 12 |
| 10 | cpu-075-latency-throughput | 26.7 | 13.6 | 13.9 | 13.4 | 2 | 2 | 15 | 10 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 15.4 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.6 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 3.3 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.7 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 16.6 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=-0.01, filtres r=0.16, flou r=0.16, degrades r=-0.13, keyframes r=-0.21, chemins r=-0.22, textes r=0.20.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 94 sur 100, total 17.8 ms (rafraîchissement 5.1, enregistrement 5.3, rastérisation 12.5) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 62 sur 100, total 21.9 ms (rafraîchissement 9.5, enregistrement 9.8, rastérisation 11.9) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 2.1 ms, maximal 20.2 ms par hologramme.
- passage 2 → 3 : écart médian 2.2 ms, maximal 21.7 ms par hologramme.
- passage 3 → 4 : écart médian 1.7 ms, maximal 20.3 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 3.8 ms, maximale 21.7 ms (cpu-020-unite-load-store).


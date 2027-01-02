# Mesures d’hologramme (chemin d’export réel, N = 2) · commit d010804c90ccb393b5678d153f29435c154a0551

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-093-identify-linux-cpu | 29.2 | 17.4 | 17.6 | 11.5 | 2 | 2 | 8 | 10 |
| 2 | cpu-032-l1-data-cache | 28.8 | 16.3 | 16.5 | 13.1 | 2 | 2 | 21 | 20 |
| 3 | cpu-095-cpu-100-percent | 27.6 | 15.1 | 15.3 | 12.4 | 2 | 2 | 14 | 12 |
| 4 | cpu-039-mesi-coherence | 27.3 | 15.7 | 15.9 | 12.4 | 2 | 2 | 32 | 34 |
| 5 | cpu-061-bus-address-data-control | 27.2 | 13.9 | 14.1 | 13.0 | 2 | 2 | 9 | 12 |
| 6 | cpu-068-socket-chipset-bios | 27.0 | 15.5 | 15.7 | 13.2 | 2 | 2 | 10 | 14 |
| 7 | cpu-044-topologie-coeurs-clusters | 26.9 | 13.1 | 13.3 | 13.4 | 2 | 2 | 31 | 23 |
| 8 | cpu-078-resource-bottleneck | 26.7 | 15.9 | 16.1 | 11.1 | 2 | 2 | 12 | 13 |
| 9 | cpu-096-no-post-diagnostic | 26.3 | 13.1 | 13.3 | 13.2 | 2 | 2 | 12 | 15 |
| 10 | cpu-097-bent-pins-socket-damage | 26.3 | 14.4 | 14.6 | 12.7 | 2 | 2 | 13 | 18 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 16.2 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.4 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 3.0 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.8 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 17.1 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.10, filtres r=0.20, flou r=0.20, degrades r=-0.01, keyframes r=-0.11, chemins r=-0.22, textes r=0.06.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 98 sur 100, total 16.8 ms (rafraîchissement 4.9, enregistrement 5.1, rastérisation 11.1) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 63 sur 100, total 21.8 ms (rafraîchissement 9.2, enregistrement 9.4, rastérisation 12.4) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 2.3 ms, maximal 30.9 ms par hologramme.
- passage 2 → 3 : écart médian 1.9 ms, maximal 22.5 ms par hologramme.
- passage 3 → 4 : écart médian 1.9 ms, maximal 10.1 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 3.5 ms, maximale 22.5 ms (cpu-017-compteur-programme).


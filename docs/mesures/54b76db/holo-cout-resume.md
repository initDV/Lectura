# Mesures d’hologramme (chemin d’export réel, N = 2) · commit 54b76db096363e3d8241588738649c8293eaf3e1

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-095-cpu-100-percent | 32.4 | 17.2 | 17.4 | 14.0 | 2 | 2 | 14 | 12 |
| 2 | cpu-093-identify-linux-cpu | 30.7 | 16.7 | 17.0 | 13.2 | 2 | 2 | 8 | 10 |
| 3 | cpu-032-l1-data-cache | 28.7 | 15.5 | 15.7 | 12.7 | 2 | 2 | 21 | 20 |
| 4 | cpu-100-classical-quantum-processor | 27.6 | 14.1 | 14.3 | 12.6 | 2 | 2 | 14 | 14 |
| 5 | cpu-061-bus-address-data-control | 26.8 | 13.6 | 13.9 | 12.9 | 2 | 2 | 9 | 12 |
| 6 | cpu-098-spectre-speculative-execution | 26.8 | 13.2 | 13.4 | 13.3 | 2 | 2 | 9 | 14 |
| 7 | cpu-085-aio-liquid-loop | 26.4 | 13.7 | 13.9 | 13.1 | 2 | 2 | 11 | 13 |
| 8 | cpu-097-bent-pins-socket-damage | 26.4 | 12.1 | 12.3 | 14.3 | 2 | 2 | 13 | 18 |
| 9 | cpu-064-memory-channels | 26.3 | 13.1 | 13.4 | 12.5 | 2 | 2 | 17 | 19 |
| 10 | cpu-096-no-post-diagnostic | 26.2 | 13.2 | 13.5 | 13.0 | 2 | 2 | 12 | 15 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 12.8 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.4 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 1.6 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.8 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 14.7 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.06, filtres r=0.16, flou r=0.16, degrades r=-0.06, keyframes r=-0.15, chemins r=-0.18, textes r=0.18.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 97 sur 100, total 17.5 ms (rafraîchissement 4.7, enregistrement 4.9, rastérisation 13.2) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 49 sur 100, total 22.5 ms (rafraîchissement 9.2, enregistrement 9.4, rastérisation 13.2) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 2.1 ms, maximal 34.1 ms par hologramme.
- passage 2 → 3 : écart médian 2.0 ms, maximal 23.4 ms par hologramme.
- passage 3 → 4 : écart médian 2.1 ms, maximal 25.3 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 3.6 ms, maximale 25.3 ms (cpu-016-registre-etat-drapeaux).


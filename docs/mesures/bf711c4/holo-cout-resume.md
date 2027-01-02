# Mesures d’hologramme (chemin d’export réel, N = 2) · commit bf711c4551b6c3a29634d08ff892e7c21ba0e662

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-001-system-overview | 41.9 | 38.9 | 40.7 | 1.2 | 2 | 2 | 22 | 28 |
| 2 | cpu-022-decodage-microcode | 39.0 | 22.3 | 22.5 | 13.5 | 2 | 2 | 14 | 14 |
| 3 | cpu-002-package-isometrique | 38.6 | 33.7 | 33.9 | 4.7 | 2 | 2 | 13 | 12 |
| 4 | cpu-100-classical-quantum-processor | 35.3 | 19.2 | 19.4 | 15.9 | 2 | 2 | 14 | 14 |
| 5 | cpu-024-cycle-instruction | 33.8 | 31.9 | 32.1 | 10.9 | 2 | 2 | 27 | 18 |
| 6 | cpu-093-identify-linux-cpu | 31.2 | 20.0 | 20.2 | 10.7 | 2 | 2 | 8 | 10 |
| 7 | cpu-032-l1-data-cache | 30.9 | 18.6 | 18.9 | 12.0 | 2 | 2 | 21 | 20 |
| 8 | cpu-037-ensembles-voies-tags | 30.5 | 19.0 | 19.2 | 11.3 | 2 | 2 | 8 | 10 |
| 9 | cpu-081-die-ihs-heatsink-path | 30.4 | 18.7 | 18.9 | 11.2 | 2 | 2 | 19 | 15 |
| 10 | cpu-090-install-remove-socket | 30.4 | 18.1 | 18.4 | 12.1 | 2 | 2 | 10 | 14 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 15.6 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.9 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 4.2 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.8 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 15.5 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.17, filtres r=0.14, flou r=0.14, degrades r=0.09, keyframes r=-0.02, chemins r=-0.03, textes r=0.12.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 96 sur 100, total 18.2 ms (rafraîchissement 5.7, enregistrement 5.9, rastérisation 12.1) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 82 sur 100, total 21.1 ms (rafraîchissement 10.7, enregistrement 10.9, rastérisation 10.2) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 2.5 ms, maximal 28.1 ms par hologramme.
- passage 2 → 3 : écart médian 2.5 ms, maximal 37.4 ms par hologramme.
- passage 3 → 4 : écart médian 2.2 ms, maximal 44.5 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 4.5 ms, maximale 44.5 ms (cpu-001-system-overview).


# Mesures d’hologramme (chemin d’export réel, N = 2) · commit 90d22ea6e240bc749b36a1ef8743dbf835652fa0

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-032-l1-data-cache | 45.6 | 29.1 | 29.4 | 4.5 | 2 | 2 | 21 | 20 |
| 2 | cpu-093-identify-linux-cpu | 30.9 | 18.8 | 19.0 | 11.9 | 2 | 2 | 8 | 10 |
| 3 | cpu-095-cpu-100-percent | 28.6 | 16.5 | 16.7 | 11.8 | 2 | 2 | 14 | 12 |
| 4 | cpu-039-mesi-coherence | 27.4 | 14.9 | 15.2 | 12.3 | 2 | 2 | 32 | 34 |
| 5 | cpu-098-spectre-speculative-execution | 26.8 | 13.3 | 13.5 | 12.7 | 2 | 2 | 9 | 14 |
| 6 | cpu-090-install-remove-socket | 26.7 | 13.0 | 13.2 | 13.4 | 2 | 2 | 10 | 14 |
| 7 | cpu-015-registres-generaux | 26.7 | 13.7 | 13.9 | 12.9 | 2 | 2 | 20 | 24 |
| 8 | cpu-056-extensions-vectorielles | 26.4 | 13.7 | 14.0 | 12.6 | 2 | 2 | 8 | 11 |
| 9 | cpu-037-ensembles-voies-tags | 26.4 | 14.7 | 14.9 | 11.2 | 2 | 2 | 8 | 10 |
| 10 | cpu-066-integrated-discrete-gpu | 26.3 | 13.5 | 13.7 | 12.6 | 2 | 2 | 11 | 11 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 14.1 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.4 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 2.5 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.8 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 16.0 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.11, filtres r=0.15, flou r=0.15, degrades r=-0.02, keyframes r=-0.04, chemins r=-0.16, textes r=0.01.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 94 sur 100, total 17.9 ms (rafraîchissement 4.9, enregistrement 5.2, rastérisation 12.7) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 51 sur 100, total 23.5 ms (rafraîchissement 9.6, enregistrement 9.8, rastérisation 13.5) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 1.8 ms, maximal 19.4 ms par hologramme.
- passage 2 → 3 : écart médian 2.0 ms, maximal 25.8 ms par hologramme.
- passage 3 → 4 : écart médian 2.0 ms, maximal 13.3 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 3.7 ms, maximale 25.8 ms (cpu-032-l1-data-cache).


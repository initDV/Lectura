# Mesures d’hologramme (chemin d’export réel, N = 2) · commit cfb7e88ce90e070215dd65d7a1310824a614187d

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-093-identify-linux-cpu | 29.7 | 17.6 | 17.7 | 11.9 | 2 | 2 | 8 | 10 |
| 2 | cpu-037-ensembles-voies-tags | 28.4 | 16.1 | 16.3 | 12.4 | 2 | 2 | 8 | 10 |
| 3 | cpu-063-pcie-cpu-lanes | 27.2 | 14.9 | 15.2 | 11.5 | 2 | 2 | 11 | 13 |
| 4 | cpu-085-aio-liquid-loop | 26.9 | 16.4 | 16.6 | 9.9 | 2 | 2 | 11 | 13 |
| 5 | cpu-095-cpu-100-percent | 26.3 | 16.0 | 16.1 | 9.0 | 2 | 2 | 14 | 12 |
| 6 | cpu-074-ipc | 26.0 | 13.9 | 14.1 | 12.0 | 2 | 2 | 7 | 8 |
| 7 | cpu-068-socket-chipset-bios | 26.0 | 14.6 | 14.8 | 11.2 | 2 | 2 | 10 | 14 |
| 8 | cpu-084-case-airflow-noise | 25.9 | 15.9 | 16.1 | 9.9 | 2 | 2 | 10 | 10 |
| 9 | cpu-015-registres-generaux | 25.8 | 15.5 | 15.7 | 10.1 | 2 | 2 | 20 | 24 |
| 10 | cpu-078-resource-bottleneck | 25.8 | 16.0 | 16.3 | 9.4 | 2 | 2 | 12 | 13 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 11.1 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.0 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 0.6 dans le top 10, 4.8 sur les cent.
- textes : moyenne 4.0 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 12.7 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.05, filtres r=0.19, flou r=0.19, degrades r=-0.04, keyframes r=-0.20, chemins r=-0.22, textes r=0.25.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 97 sur 100, total 16.5 ms (rafraîchissement 4.0, enregistrement 4.1, rastérisation 12.3) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 74 sur 100, total 20.1 ms (rafraîchissement 9.6, enregistrement 9.7, rastérisation 11.2) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 1.9 ms, maximal 10.8 ms par hologramme.
- passage 2 → 3 : écart médian 2.2 ms, maximal 20.4 ms par hologramme.
- passage 3 → 4 : écart médian 2.2 ms, maximal 20.1 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 3.6 ms, maximale 20.4 ms (cpu-047-changement-contexte).


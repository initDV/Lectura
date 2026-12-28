# Mesures d’hologramme (chemin d’export réel, N = 2) · commit 0b63fc419cdd497bbd94cfa9369edb18cfa646de

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-093-identify-linux-cpu | 34.1 | 20.9 | 21.5 | 11.3 | 2 | 2 | 8 | 10 |
| 2 | cpu-078-resource-bottleneck | 29.7 | 18.3 | 18.6 | 11.1 | 2 | 2 | 12 | 13 |
| 3 | cpu-039-mesi-coherence | 29.3 | 18.3 | 18.6 | 10.7 | 2 | 2 | 32 | 34 |
| 4 | cpu-012-topologie-package-coeurs | 29.0 | 16.9 | 17.5 | 11.6 | 2 | 2 | 24 | 20 |
| 5 | cpu-074-ipc | 28.8 | 15.0 | 15.6 | 13.4 | 2 | 2 | 7 | 8 |
| 6 | cpu-069-vrm-eps-power | 28.4 | 15.7 | 16.1 | 10.9 | 2 | 2 | 12 | 12 |
| 7 | cpu-084-case-airflow-noise | 28.1 | 16.9 | 17.3 | 10.9 | 2 | 2 | 10 | 10 |
| 8 | cpu-056-extensions-vectorielles | 27.8 | 15.4 | 15.7 | 11.2 | 2 | 2 | 8 | 11 |
| 9 | cpu-095-cpu-100-percent | 27.7 | 17.3 | 17.8 | 10.5 | 2 | 2 | 14 | 12 |
| 10 | cpu-097-bent-pins-socket-damage | 27.5 | 16.7 | 17.2 | 10.3 | 2 | 2 | 13 | 18 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 14.0 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.4 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 1.7 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.8 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 14.8 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.02, filtres r=0.14, flou r=0.14, degrades r=-0.04, keyframes r=-0.08, chemins r=-0.21, textes r=0.13.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 88 sur 100, total 19.1 ms (rafraîchissement 6.1, enregistrement 6.5, rastérisation 12.5) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 69 sur 100, total 22.0 ms (rafraîchissement 10.6, enregistrement 11.2, rastérisation 11.3) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 2.5 ms, maximal 18.2 ms par hologramme.
- passage 2 → 3 : écart médian 2.0 ms, maximal 18.4 ms par hologramme.
- passage 3 → 4 : écart médian 1.7 ms, maximal 18.5 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 3.4 ms, maximale 18.5 ms (cpu-063-pcie-cpu-lanes).


# Mesures d’hologramme (chemin d’export réel, N = 2) · commit 41ed8575a3e267fe8c11b6e07dd9e412eceb347f

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-015-registres-generaux | 43.6 | 34.4 | 34.5 | 9.0 | 2 | 2 | 20 | 24 |
| 2 | cpu-063-pcie-cpu-lanes | 37.0 | 22.3 | 22.4 | 11.6 | 2 | 2 | 11 | 13 |
| 3 | cpu-067-nvme-dma | 33.2 | 21.0 | 21.1 | 12.1 | 2 | 2 | 11 | 12 |
| 4 | cpu-093-identify-linux-cpu | 33.2 | 21.5 | 21.7 | 10.7 | 2 | 2 | 8 | 10 |
| 5 | cpu-001-system-overview | 32.1 | 18.8 | 20.0 | 12.1 | 2 | 2 | 22 | 28 |
| 6 | cpu-095-cpu-100-percent | 31.9 | 19.3 | 19.5 | 12.4 | 2 | 2 | 14 | 12 |
| 7 | cpu-016-registre-etat-drapeaux | 31.8 | 18.5 | 18.7 | 12.3 | 2 | 2 | 14 | 12 |
| 8 | cpu-084-case-airflow-noise | 31.1 | 17.6 | 17.7 | 13.5 | 2 | 2 | 10 | 10 |
| 9 | cpu-078-resource-bottleneck | 30.7 | 18.8 | 18.9 | 10.0 | 2 | 2 | 12 | 13 |
| 10 | cpu-058-apple-silicon-soc | 30.3 | 18.5 | 18.7 | 12.4 | 2 | 2 | 27 | 22 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 14.9 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.2 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 4.1 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.9 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 15.6 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.17, filtres r=0.23, flou r=0.23, degrades r=0.02, keyframes r=-0.17, chemins r=-0.07, textes r=0.20.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 100 sur 100, total 16.3 ms (rafraîchissement 5.1, enregistrement 5.3, rastérisation 10.2) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 58 sur 100, total 24.5 ms (rafraîchissement 10.9, enregistrement 11.0, rastérisation 13.5) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 2.5 ms, maximal 19.5 ms par hologramme.
- passage 2 → 3 : écart médian 2.5 ms, maximal 26.3 ms par hologramme.
- passage 3 → 4 : écart médian 3.0 ms, maximal 39.0 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 4.4 ms, maximale 39.0 ms (cpu-017-compteur-programme).


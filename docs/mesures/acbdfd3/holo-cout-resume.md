# Mesures d’hologramme (chemin d’export réel, N = 2) · commit acbdfd33ef7c52143eabc25cf7499e6dfb0ff76a

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-095-cpu-100-percent | 29.0 | 16.0 | 16.1 | 10.1 | 2 | 2 | 14 | 12 |
| 2 | cpu-093-identify-linux-cpu | 27.8 | 18.5 | 18.6 | 9.5 | 2 | 2 | 8 | 10 |
| 3 | cpu-084-case-airflow-noise | 27.5 | 17.3 | 17.5 | 10.0 | 2 | 2 | 10 | 10 |
| 4 | cpu-085-aio-liquid-loop | 25.6 | 15.6 | 15.8 | 9.9 | 2 | 2 | 11 | 13 |
| 5 | cpu-054-riscv-base-extensions | 25.6 | 16.1 | 16.2 | 9.4 | 2 | 2 | 14 | 14 |
| 6 | cpu-039-mesi-coherence | 25.6 | 16.5 | 16.6 | 9.1 | 2 | 2 | 32 | 34 |
| 7 | cpu-032-l1-data-cache | 25.5 | 16.5 | 16.6 | 9.6 | 2 | 2 | 21 | 20 |
| 8 | cpu-015-registres-generaux | 25.4 | 15.8 | 16.0 | 9.4 | 2 | 2 | 20 | 24 |
| 9 | cpu-037-ensembles-voies-tags | 25.0 | 15.8 | 15.9 | 9.0 | 2 | 2 | 8 | 10 |
| 10 | cpu-074-ipc | 24.9 | 15.0 | 15.1 | 9.8 | 2 | 2 | 7 | 8 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 14.5 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.4 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 2.5 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.7 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 15.5 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.01, filtres r=0.19, flou r=0.19, degrades r=-0.07, keyframes r=-0.11, chemins r=-0.24, textes r=0.12.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 99 sur 100, total 14.8 ms (rafraîchissement 3.3, enregistrement 3.4, rastérisation 10.4) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 63 sur 100, total 19.6 ms (rafraîchissement 9.5, enregistrement 9.6, rastérisation 9.9) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 2.0 ms, maximal 39.6 ms par hologramme.
- passage 2 → 3 : écart médian 1.8 ms, maximal 20.3 ms par hologramme.
- passage 3 → 4 : écart médian 1.9 ms, maximal 16.7 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 3.2 ms, maximale 20.3 ms (cpu-023-format-instruction-binaire).


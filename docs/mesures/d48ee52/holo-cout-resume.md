# Mesures d’hologramme (chemin d’export réel, N = 2) · commit d48ee52b7a1aac38bfd2c1333d8cefbc9d23a320

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-061-bus-address-data-control | 34.2 | 12.5 | 12.7 | 17.7 | 2 | 2 | 9 | 12 |
| 2 | cpu-093-identify-linux-cpu | 31.4 | 16.8 | 17.0 | 14.4 | 2 | 2 | 8 | 10 |
| 3 | cpu-068-socket-chipset-bios | 30.3 | 14.5 | 14.7 | 13.4 | 2 | 2 | 10 | 14 |
| 4 | cpu-084-case-airflow-noise | 29.5 | 13.9 | 14.2 | 14.3 | 2 | 2 | 10 | 10 |
| 5 | cpu-042-smt-threads | 29.5 | 15.0 | 15.2 | 14.2 | 2 | 2 | 17 | 21 |
| 6 | cpu-095-cpu-100-percent | 29.0 | 15.1 | 15.3 | 13.7 | 2 | 2 | 14 | 12 |
| 7 | cpu-078-resource-bottleneck | 28.9 | 15.0 | 15.2 | 14.2 | 2 | 2 | 12 | 13 |
| 8 | cpu-032-l1-data-cache | 27.9 | 17.6 | 17.8 | 10.1 | 2 | 2 | 21 | 20 |
| 9 | cpu-100-classical-quantum-processor | 27.9 | 14.0 | 14.2 | 13.1 | 2 | 2 | 14 | 14 |
| 10 | cpu-072-frequency-ghz | 27.7 | 14.5 | 14.7 | 12.7 | 2 | 2 | 8 | 10 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 12.3 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.4 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 1.6 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.8 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 13.6 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=-0.01, filtres r=0.20, flou r=0.20, degrades r=-0.14, keyframes r=-0.24, chemins r=-0.27, textes r=0.28.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 100 sur 100, total 16.9 ms (rafraîchissement 4.4, enregistrement 4.6, rastérisation 12.3) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 58 sur 100, total 23.0 ms (rafraîchissement 10.0, enregistrement 10.2, rastérisation 14.3) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 1.8 ms, maximal 29.5 ms par hologramme.
- passage 2 → 3 : écart médian 2.8 ms, maximal 25.5 ms par hologramme.
- passage 3 → 4 : écart médian 2.7 ms, maximal 19.2 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 4.3 ms, maximale 25.5 ms (cpu-048-interruptions-exceptions-traps).


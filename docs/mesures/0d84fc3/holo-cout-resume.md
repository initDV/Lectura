# Mesures d’hologramme (chemin d’export réel, N = 2) · commit 0d84fc353e512ea7f6d11c0d449bdd50f3e9542a

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-072-frequency-ghz | 32.2 | 13.7 | 13.9 | 18.3 | 2 | 2 | 8 | 10 |
| 2 | cpu-067-nvme-dma | 31.1 | 14.8 | 15.0 | 12.8 | 2 | 2 | 11 | 12 |
| 3 | cpu-053-arm-aarch64 | 30.3 | 14.7 | 14.9 | 15.1 | 2 | 2 | 19 | 17 |
| 4 | cpu-095-cpu-100-percent | 30.0 | 16.6 | 16.9 | 13.4 | 2 | 2 | 14 | 12 |
| 5 | cpu-093-identify-linux-cpu | 30.0 | 17.5 | 17.7 | 12.3 | 2 | 2 | 8 | 10 |
| 6 | cpu-032-l1-data-cache | 29.4 | 16.0 | 16.2 | 13.2 | 2 | 2 | 21 | 20 |
| 7 | cpu-039-mesi-coherence | 29.3 | 13.5 | 13.8 | 13.3 | 2 | 2 | 32 | 34 |
| 8 | cpu-023-format-instruction-binaire | 29.3 | 13.6 | 13.8 | 15.4 | 2 | 2 | 27 | 17 |
| 9 | cpu-100-classical-quantum-processor | 28.8 | 14.1 | 14.3 | 14.8 | 2 | 2 | 14 | 14 |
| 10 | cpu-078-resource-bottleneck | 28.7 | 15.3 | 15.5 | 13.7 | 2 | 2 | 12 | 13 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 16.6 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.7 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 2.8 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.8 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 15.9 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=-0.08, filtres r=0.18, flou r=0.18, degrades r=-0.11, keyframes r=-0.18, chemins r=-0.29, textes r=0.21.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 97 sur 100, total 18.1 ms (rafraîchissement 4.8, enregistrement 5.0, rastérisation 13.0) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 80 sur 100, total 21.0 ms (rafraîchissement 9.4, enregistrement 9.6, rastérisation 11.4) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 2.6 ms, maximal 22.1 ms par hologramme.
- passage 2 → 3 : écart médian 2.3 ms, maximal 18.9 ms par hologramme.
- passage 3 → 4 : écart médian 2.2 ms, maximal 14.9 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 3.9 ms, maximale 20.3 ms (cpu-003-substrat-interposeur).


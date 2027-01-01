# Mesures d’hologramme (chemin d’export réel, N = 2) · commit 1405b35413f1eb7e405459687ac33c61c0606af1

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-095-cpu-100-percent | 33.0 | 16.7 | 16.9 | 14.2 | 2 | 2 | 14 | 12 |
| 2 | cpu-039-mesi-coherence | 32.6 | 14.6 | 14.8 | 13.0 | 2 | 2 | 32 | 34 |
| 3 | cpu-046-affinite-cpu-cpuset | 31.4 | 22.1 | 22.3 | 9.1 | 2 | 2 | 22 | 17 |
| 4 | cpu-082-thermal-paste-contact | 30.6 | 13.8 | 14.0 | 13.2 | 2 | 2 | 10 | 10 |
| 5 | cpu-093-identify-linux-cpu | 30.0 | 18.1 | 18.3 | 13.1 | 2 | 2 | 8 | 10 |
| 6 | cpu-032-l1-data-cache | 28.6 | 14.5 | 14.9 | 13.9 | 2 | 2 | 21 | 20 |
| 7 | cpu-067-nvme-dma | 28.5 | 13.9 | 14.2 | 14.7 | 2 | 2 | 11 | 12 |
| 8 | cpu-001-system-overview | 28.0 | 12.9 | 14.0 | 14.0 | 2 | 2 | 22 | 28 |
| 9 | cpu-078-resource-bottleneck | 27.8 | 14.5 | 14.8 | 13.0 | 2 | 2 | 12 | 13 |
| 10 | cpu-100-classical-quantum-processor | 27.6 | 13.8 | 14.1 | 13.5 | 2 | 2 | 14 | 14 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 16.6 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.6 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 4.8 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.7 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 17.0 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.02, filtres r=0.14, flou r=0.14, degrades r=-0.06, keyframes r=-0.18, chemins r=-0.22, textes r=0.14.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 91 sur 100, total 18.9 ms (rafraîchissement 4.6, enregistrement 4.9, rastérisation 14.0) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 82 sur 100, total 20.8 ms (rafraîchissement 8.5, enregistrement 9.0, rastérisation 11.8) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 2.9 ms, maximal 26.5 ms par hologramme.
- passage 2 → 3 : écart médian 1.9 ms, maximal 12.8 ms par hologramme.
- passage 3 → 4 : écart médian 2.1 ms, maximal 19.9 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 4.0 ms, maximale 24.6 ms (cpu-039-mesi-coherence).


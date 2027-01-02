# Mesures d’hologramme (chemin d’export réel, N = 2) · commit 087dbebfcbfcf9f6ee43a4a7023a80c3c86d0eaf

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-006-socket-detrompeur | 35.6 | 13.8 | 14.1 | 21.7 | 2 | 2 | 11 | 13 |
| 2 | cpu-093-identify-linux-cpu | 34.5 | 22.7 | 23.0 | 10.8 | 2 | 2 | 8 | 10 |
| 3 | cpu-078-resource-bottleneck | 32.4 | 19.9 | 20.3 | 12.1 | 2 | 2 | 12 | 13 |
| 4 | cpu-042-smt-threads | 29.8 | 16.8 | 17.2 | 12.7 | 2 | 2 | 17 | 21 |
| 5 | cpu-039-mesi-coherence | 29.6 | 17.9 | 18.2 | 11.6 | 2 | 2 | 32 | 34 |
| 6 | cpu-054-riscv-base-extensions | 29.5 | 16.1 | 16.4 | 12.7 | 2 | 2 | 14 | 14 |
| 7 | cpu-095-cpu-100-percent | 29.4 | 17.5 | 17.8 | 10.7 | 2 | 2 | 14 | 12 |
| 8 | cpu-067-nvme-dma | 29.1 | 18.4 | 18.7 | 11.4 | 2 | 2 | 11 | 12 |
| 9 | cpu-100-classical-quantum-processor | 29.0 | 15.6 | 15.9 | 13.4 | 2 | 2 | 14 | 14 |
| 10 | cpu-096-no-post-diagnostic | 28.7 | 15.3 | 15.7 | 12.3 | 2 | 2 | 12 | 15 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 14.5 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.6 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 2.3 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.6 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 15.8 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.06, filtres r=0.22, flou r=0.22, degrades r=-0.02, keyframes r=-0.11, chemins r=-0.18, textes r=0.08.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 98 sur 100, total 16.5 ms (rafraîchissement 6.4, enregistrement 6.7, rastérisation 11.4) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 56 sur 100, total 23.5 ms (rafraîchissement 11.4, enregistrement 11.9, rastérisation 12.2) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 2.6 ms, maximal 21.9 ms par hologramme.
- passage 2 → 3 : écart médian 2.4 ms, maximal 24.0 ms par hologramme.
- passage 3 → 4 : écart médian 2.3 ms, maximal 25.3 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 3.9 ms, maximale 26.7 ms (cpu-016-registre-etat-drapeaux).


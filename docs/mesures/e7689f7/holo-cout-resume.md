# Mesures d’hologramme (chemin d’export réel, N = 2) · commit e7689f7755496145c3e36379aa59316c8b263552

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-074-ipc | 23.2 | 10.7 | 10.8 | 11.7 | 2 | 2 | 7 | 8 |
| 2 | cpu-093-identify-linux-cpu | 22.7 | 12.2 | 12.3 | 10.0 | 2 | 2 | 8 | 10 |
| 3 | cpu-042-smt-threads | 21.8 | 11.3 | 11.4 | 9.5 | 2 | 2 | 17 | 21 |
| 4 | cpu-037-ensembles-voies-tags | 21.4 | 11.8 | 11.9 | 10.3 | 2 | 2 | 8 | 10 |
| 5 | cpu-056-extensions-vectorielles | 21.4 | 11.2 | 11.3 | 10.1 | 2 | 2 | 8 | 11 |
| 6 | cpu-054-riscv-base-extensions | 21.0 | 10.7 | 10.9 | 10.1 | 2 | 2 | 14 | 14 |
| 7 | cpu-039-mesi-coherence | 21.0 | 10.1 | 10.2 | 9.9 | 2 | 2 | 32 | 34 |
| 8 | cpu-046-affinite-cpu-cpuset | 20.6 | 9.6 | 9.7 | 10.3 | 2 | 2 | 22 | 17 |
| 9 | cpu-063-pcie-cpu-lanes | 20.5 | 10.8 | 10.9 | 9.3 | 2 | 2 | 11 | 13 |
| 10 | cpu-069-vrm-eps-power | 20.4 | 10.4 | 10.5 | 10.0 | 2 | 2 | 12 | 12 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 13.9 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.4 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 2.7 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.7 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 15.0 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.06, filtres r=0.24, flou r=0.24, degrades r=-0.09, keyframes r=-0.23, chemins r=-0.16, textes r=0.14.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 100 sur 100, total 11.8 ms (rafraîchissement 2.8, enregistrement 2.9, rastérisation 8.7) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 36 sur 100, total 18.3 ms (rafraîchissement 6.9, enregistrement 7.0, rastérisation 10.4) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 1.6 ms, maximal 8.7 ms par hologramme.
- passage 2 → 3 : écart médian 1.7 ms, maximal 9.4 ms par hologramme.
- passage 3 → 4 : écart médian 2.0 ms, maximal 8.8 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 2.9 ms, maximale 9.4 ms (cpu-042-smt-threads).


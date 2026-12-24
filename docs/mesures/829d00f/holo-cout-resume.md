# Mesures d’hologramme (chemin d’export réel, N = 2) · commit 829d00ff3351db5bec8a8bf425393eab2ec885f1

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-093-identify-linux-cpu | 29.0 | 18.5 | 18.7 | 10.3 | 2 | 2 | 8 | 10 |
| 2 | cpu-032-l1-data-cache | 28.7 | 15.6 | 15.8 | 12.9 | 2 | 2 | 21 | 20 |
| 3 | cpu-095-cpu-100-percent | 28.5 | 15.8 | 16.0 | 12.5 | 2 | 2 | 14 | 12 |
| 4 | cpu-039-mesi-coherence | 28.3 | 15.8 | 16.0 | 12.7 | 2 | 2 | 32 | 34 |
| 5 | cpu-042-smt-threads | 27.6 | 14.2 | 14.4 | 13.8 | 2 | 2 | 17 | 21 |
| 6 | cpu-100-classical-quantum-processor | 27.6 | 13.8 | 14.0 | 13.5 | 2 | 2 | 14 | 14 |
| 7 | cpu-049-atomiques-barrieres-memoire | 27.3 | 14.9 | 15.2 | 2.9 | 2 | 2 | 22 | 16 |
| 8 | cpu-054-riscv-base-extensions | 26.5 | 12.3 | 12.5 | 13.2 | 2 | 2 | 14 | 14 |
| 9 | cpu-061-bus-address-data-control | 26.5 | 13.3 | 13.5 | 12.8 | 2 | 2 | 9 | 12 |
| 10 | cpu-015-registres-generaux | 26.4 | 13.8 | 14.0 | 13.3 | 2 | 2 | 20 | 24 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 17.1 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 3.0 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 3.6 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.6 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 17.7 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.08, filtres r=0.14, flou r=0.14, degrades r=-0.01, keyframes r=-0.17, chemins r=-0.25, textes r=0.24.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 91 sur 100, total 18.5 ms (rafraîchissement 4.5, enregistrement 4.8, rastérisation 13.7) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 57 sur 100, total 22.4 ms (rafraîchissement 9.7, enregistrement 10.0, rastérisation 11.5) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 2.8 ms, maximal 19.7 ms par hologramme.
- passage 2 → 3 : écart médian 2.6 ms, maximal 12.4 ms par hologramme.
- passage 3 → 4 : écart médian 2.7 ms, maximal 18.5 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 4.3 ms, maximale 19.1 ms (cpu-100-classical-quantum-processor).


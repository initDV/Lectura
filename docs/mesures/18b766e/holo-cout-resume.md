# Mesures d’hologramme (chemin d’export réel, N = 2) · commit 18b766eacc242a8225635dee166f0ed1b02ab584

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-053-arm-aarch64 | 23.5 | 10.7 | 10.8 | 11.1 | 2 | 2 | 19 | 17 |
| 2 | cpu-033-cache-l2 | 22.4 | 13.7 | 13.8 | 9.5 | 2 | 2 | 13 | 14 |
| 3 | cpu-015-registres-generaux | 21.7 | 12.8 | 12.9 | 8.8 | 2 | 2 | 20 | 24 |
| 4 | cpu-097-bent-pins-socket-damage | 21.3 | 9.5 | 9.6 | 10.2 | 2 | 2 | 13 | 18 |
| 5 | cpu-096-no-post-diagnostic | 21.3 | 11.5 | 11.6 | 8.6 | 2 | 2 | 12 | 15 |
| 6 | cpu-095-cpu-100-percent | 21.2 | 11.8 | 12.0 | 9.9 | 2 | 2 | 14 | 12 |
| 7 | cpu-093-identify-linux-cpu | 21.1 | 11.6 | 11.7 | 8.5 | 2 | 2 | 8 | 10 |
| 8 | cpu-058-apple-silicon-soc | 21.0 | 11.0 | 11.1 | 9.6 | 2 | 2 | 27 | 22 |
| 9 | cpu-063-pcie-cpu-lanes | 21.0 | 11.8 | 12.0 | 9.2 | 2 | 2 | 11 | 13 |
| 10 | cpu-042-smt-threads | 20.4 | 10.9 | 11.0 | 9.4 | 2 | 2 | 17 | 21 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 15.4 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.2 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 3.9 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.9 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 16.6 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.02, filtres r=0.16, flou r=0.16, degrades r=-0.05, keyframes r=-0.24, chemins r=-0.23, textes r=0.24.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 97 sur 100, total 12.9 ms (rafraîchissement 3.8, enregistrement 3.9, rastérisation 8.9) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 93 sur 100, total 13.6 ms (rafraîchissement 6.4, enregistrement 6.5, rastérisation 7.8) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 1.9 ms, maximal 21.7 ms par hologramme.
- passage 2 → 3 : écart médian 1.7 ms, maximal 27.7 ms par hologramme.
- passage 3 → 4 : écart médian 1.9 ms, maximal 26.7 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 3.1 ms, maximale 27.7 ms (cpu-068-socket-chipset-bios).


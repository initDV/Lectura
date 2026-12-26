# Mesures d’hologramme (chemin d’export réel, N = 2) · commit 1966fe93b479d6a869ffddd2f89749e4b342d64a

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-093-identify-linux-cpu | 31.6 | 18.2 | 18.5 | 12.9 | 2 | 2 | 8 | 10 |
| 2 | cpu-100-classical-quantum-processor | 29.4 | 14.6 | 14.8 | 14.7 | 2 | 2 | 14 | 14 |
| 3 | cpu-084-case-airflow-noise | 29.0 | 14.9 | 15.1 | 13.8 | 2 | 2 | 10 | 10 |
| 4 | cpu-078-resource-bottleneck | 28.8 | 14.1 | 14.4 | 14.4 | 2 | 2 | 12 | 13 |
| 5 | cpu-037-ensembles-voies-tags | 28.6 | 14.3 | 14.6 | 12.1 | 2 | 2 | 8 | 10 |
| 6 | cpu-095-cpu-100-percent | 28.5 | 15.4 | 15.6 | 11.4 | 2 | 2 | 14 | 12 |
| 7 | cpu-039-mesi-coherence | 28.5 | 14.5 | 14.9 | 13.2 | 2 | 2 | 32 | 34 |
| 8 | cpu-042-smt-threads | 27.9 | 13.0 | 13.2 | 14.3 | 2 | 2 | 17 | 21 |
| 9 | cpu-001-system-overview | 27.7 | 11.5 | 12.5 | 14.0 | 2 | 2 | 22 | 28 |
| 10 | cpu-090-install-remove-socket | 27.4 | 13.4 | 13.6 | 13.8 | 2 | 2 | 10 | 14 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 14.7 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.6 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 4.0 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.7 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 16.6 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=-0.02, filtres r=0.09, flou r=0.09, degrades r=-0.08, keyframes r=-0.15, chemins r=-0.19, textes r=0.12.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 80 sur 100, total 20.5 ms (rafraîchissement 4.5, enregistrement 4.7, rastérisation 15.9) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 82 sur 100, total 20.3 ms (rafraîchissement 9.7, enregistrement 9.9, rastérisation 8.6) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 2.8 ms, maximal 30.8 ms par hologramme.
- passage 2 → 3 : écart médian 2.9 ms, maximal 26.8 ms par hologramme.
- passage 3 → 4 : écart médian 2.3 ms, maximal 13.4 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 4.2 ms, maximale 26.8 ms (cpu-012-topologie-package-coeurs).


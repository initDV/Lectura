# Mesures d’hologramme (chemin d’export réel, N = 2) · commit 2fc0655c04436c6ea9edd21b1ad022b8f444b23f

100 hologrammes du pack 001-processeur, 720p (zone 640 × 720), 4 passages. Chiffres en ms par image,
médiane des passages 2 à 4. Émulateur : rendu logiciel, pas un téléphone.

## Dix plus lourds

| Rang | Id | Total ms | Rafraîchissement | Enregistrement | Rastérisation | Filtres | Flou | Dégradés | Ko |
|---|---|---|---|---|---|---|---|---|---|
| 1 | cpu-037-ensembles-voies-tags | 33.2 | 21.2 | 21.4 | 11.1 | 2 | 2 | 8 | 10 |
| 2 | cpu-093-identify-linux-cpu | 32.0 | 21.8 | 22.0 | 10.9 | 2 | 2 | 8 | 10 |
| 3 | cpu-001-system-overview | 31.9 | 19.3 | 20.4 | 11.5 | 2 | 2 | 22 | 28 |
| 4 | cpu-078-resource-bottleneck | 31.7 | 20.3 | 20.6 | 11.5 | 2 | 2 | 12 | 13 |
| 5 | cpu-058-apple-silicon-soc | 30.5 | 18.3 | 18.5 | 11.9 | 2 | 2 | 27 | 22 |
| 6 | cpu-032-l1-data-cache | 30.5 | 17.9 | 18.2 | 10.9 | 2 | 2 | 21 | 20 |
| 7 | cpu-100-classical-quantum-processor | 30.3 | 19.1 | 19.3 | 12.2 | 2 | 2 | 14 | 14 |
| 8 | cpu-039-mesi-coherence | 30.0 | 20.4 | 20.6 | 10.4 | 2 | 2 | 32 | 34 |
| 9 | cpu-095-cpu-100-percent | 29.7 | 19.0 | 19.2 | 10.5 | 2 | 2 | 14 | 12 |
| 10 | cpu-084-case-airflow-noise | 29.6 | 18.0 | 18.2 | 11.5 | 2 | 2 | 10 | 10 |

### Ce qu’ils ont en commun (dix plus lourds comparés aux cent)

- filtres : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- flous gaussiens : moyenne 2.0 dans le top 10, 2.0 sur les cent.
- dégradés : moyenne 16.8 dans le top 10, 15.3 sur les cent.
- @keyframes : moyenne 2.6 dans le top 10, 2.6 sur les cent.
- <animate (SMIL) : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- masques/découpes : moyenne 0.0 dans le top 10, 0.0 sur les cent.
- chemins : moyenne 4.9 dans le top 10, 4.8 sur les cent.
- textes : moyenne 3.7 dans le top 10, 3.8 sur les cent.
- Ko : moyenne 17.3 dans le top 10, 14.9 sur les cent.

Corrélation (Pearson) entre le temps total et : ko r=0.11, filtres r=0.21, flou r=0.21, degrades r=0.01, keyframes r=-0.17, chemins r=-0.11, textes r=0.20.

## CPU-020 et CPU-062

- cpu-020-unite-load-store (CPU-020 — Unité load/store et interface mémoire) : rang 99 sur 100, total 17.6 ms (rafraîchissement 5.4, enregistrement 5.6, rastérisation 11.8) ; 13 Ko, 1 filtres, 10 dégradés, 9 chemins, 4 textes.
- cpu-062-ring-mesh-fabric (CPU-062 — Anneau  mesh ou fabric) : rang 61 sur 100, total 23.5 ms (rafraîchissement 11.2, enregistrement 11.4, rastérisation 12.5) ; 12 Ko, 2 filtres, 9 dégradés, 0 chemins, 4 textes.

## Écart entre deux passages

- passage 1 → 2 : écart médian 2.6 ms, maximal 14.9 ms par hologramme.
- passage 2 → 3 : écart médian 2.2 ms, maximal 33.5 ms par hologramme.
- passage 3 → 4 : écart médian 2.1 ms, maximal 37.6 ms par hologramme.
- max − min sur les passages 2 à 4 : médiane 3.6 ms, maximale 37.6 ms (cpu-001-system-overview).


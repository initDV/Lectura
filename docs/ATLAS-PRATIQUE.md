# Atlas pratique — 10 000 nouveaux HOLO

La série 06 porte le catalogue éditorial à **25 005 planches** : les 10 000 du Grand Atlas, les 5 000 des premières séries Atelier, les cinq planches de récits, puis les 10 000 de cette série. Les **15 005 premières** gardent leur ordre, leurs données, leurs SVG et leurs gestes. Le catalogue principal ajoute 70 000 dessins SVG officialisés, pour **95 005 fiches partagées**. La série est incluse dans les sources du candidat ; elle ne constitue pas une publication sur Pages ou en Release.

| Domaine | Repères de pratique | Fiches de référence | Total ajouté |
| --- | ---: | ---: | ---: |
| Termux : Android, paquets et services | 11 | 611 | **622** |
| Kali Linux | 11 | — | **11** |
| Debian | 13 | — | **13** |
| Ubuntu | 10 | — | **10** |
| GNU/Linux : démarrage et portabilité | 5 | — | **5** |
| GitHub : dépôts, collaboration et métadonnées REST | 16 | 84 | **100** |
| Scripts shell et automatisation locale | 13 | — | **13** |
| Python | — | 1 447 | **1 447** |
| Node.js | — | 380 | **380** |
| Go | — | 2 484 | **2 484** |
| Java | — | 4 915 | **4 915** |
| **Total** | **79** | **9 921** | **10 000** |

## Ce que montrent les SVG

- Les **repères** sont dessinés sujet par sujet. La planche Kali Linux montre les imports Debian, leur adaptation et l’image produite. Kali Purple suit un flux de supervision, des journaux au triage, côté défense. La matrice GitHub Actions affiche six combinaisons précises ; le shebang sépare l’exécution directe de l’appel explicite à un interpréteur.
- Un **paquet Termux** montre les liens déclarés relevés dans un instantané des recettes : exigences, recommandations, construction ou liens inverses. Une notation `A | B` est une alternative. Les longueurs sous les noms comparent les nombres d’exigences statiques relevées. Ce ne sont ni une résolution APT complète, ni des tailles de téléchargement. Les recettes ne sont pas exécutées.
- Une **route GitHub REST** montre le chemin `GET`, un échantillon de ses paramètres et des champs de la réponse documentée. C’est une carte du contrat de lecture, pas un appel au réseau ni un résultat obtenu avec un compte.
- Une **API de programmation** montre des entrées et résultats déclarés, des membres publics, ou une coupe annotée de l’implémentation. Pour une coupe : la rangée numérote les instructions du premier niveau ; les rameaux représentent leurs catégories et leur imbrication ; la barre du bas résume leurs proportions. C’est une **lecture statique du code**, pas une trace d’exécution ni une mesure de vitesse. Les surcharges restent sur une seule fiche, et les groupes longs sont abrégés et comptés. Le lien source donne le détail.

Les diagrammes de référence partagent une grammaire de lecture, pas un dessin dont seul le texte change. Le rendu code l’ordre et les types, les liens ou les nombres réellement relevés ; aucun décalage décoratif, graine aléatoire ou hachage d’identifiant ne sert à distinguer les fiches. La sélection compare la géométrie sans texte ni couleur, ainsi que les titres et les déclencheurs normalisés, avant de compter un ajout. Les contrôles automatiques ne tiennent pas lieu d’une revue humaine de chaque API.

## Essayer dans Lectura

1. Dans **À propos → Catalogue Atlas**, choisir **Tech** puis par exemple **Distributions — Kali Linux**, **Termux — pratique**, **GitHub — collaboration** ou **Programmation — Java**. Chaque fiche propose une phrase d’essai et sa référence.
2. Coller une phrase par ligne, activer **Atlas**, puis **Aperçu sans son**. Les mentions affirmées déclenchent une planche à la fois. Dans un segment avec deux sujets concurrents, Lectura préfère conserver le texte.

```text
Dans **Kali Linux**, la base Debian est adaptée avant la publication d’une image.
Avec Kali Purple, la collecte centrale met les journaux à disposition du triage.
PRoot Distro dans Termux utilise le noyau Android.
Le dépôt GitHub reste distinct de la copie de travail.
On déplace la date avec Java time LocalDate plusMonths.
```

Le [texte de recette](../tests/fixtures/atlas-pratique.mjs), écrit pour cette série, donne **14 projections sur 16 segments** (dont la machine virtuelle historique). Les termes seuls comme `readFile` n’activent pas une API : utiliser la phrase qualifiée proposée par la fiche. Comme avec les séries précédentes, le minutage sans sous-titres reste une estimation.

## Répertoire, tests et galerie

```sh
npm test
node tools/atlas-atelier.mjs --check
node tools/atlas-export-atelier.mjs /chemin/nouveau-dossier
# Avec Chromium et Playwright configurés :
node tests/atlas-pratique.browser.mjs rapport.json
```

Le contrôle Chromium ouvre les **10 000 SVG** hors ligne à une largeur de 320 px et signale les dessins vides et les fuites de cadre ou collisions de textes. Les tests de build contrôlent la parité éditoriale, Web et assets natifs : ordre, octets, alias, classement et sources. La recette Android embarque les 95 045 entrées Android (95 005 partagées et 40 HOLO locaux), ainsi que les 30 147 alias Atelier, dans des lots de test bornés ; la vérification sur appareil reste distincte de leur préparation. Pour les imports, [sources et licences](../tools/atlas-data/atelier/REFERENCES.md#série-06--atlas-pratique) et [reproduction](../tools/atlas-data/atelier/serie-06/README.md).

## Candidat Android signé nº 95 et recette Web

- **Android 12 (émulateur)** : [recette du candidat nº 95](https://github.com/initDV/Lectura/actions/runs/46664278606), [ZIP signé](https://github.com/initDV/Lectura/actions/runs/46664278606/artifacts/15498965857). Tous les **25 005 SVG** sont rendus en mode avion ; **16 429 poses**, **30 147 alias Atelier** et **198 segments** sont contrôlés. Mises à jour depuis les versionCodes 67 et 94 testées avec conservation des données. L’essai ne mesure pas les performances sur un téléphone ARM64 physique.
- **Web** : 443 tests automatisés, validation Chromium des 10 000 nouveaux SVG à 320 px, puis lecture des **25 005 SVG** hors ligne et **6 760 animations** dont les repères de pratique. PNG, vidéo et reprise du cache testés. La migration depuis 15 005 fiches conserve projets, WAV et réglages.

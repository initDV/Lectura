# État du studio Android

Fichier tenu à jour à chaque étape. Référence : [Inventaire du studio](INVENTAIRE-STUDIO-ANDROID.md).

Règle de travail : une étape à la fois. Passage à l’étape suivante seulement après validation de l’utilisateur. Aucune fonction hors de l’étape en cours.

## Étapes

| # | Étape | Statut |
| --- | --- | --- |
| 1 | Export vertical : une composition par format (9:16, 1:1, 16:9), aperçu = cadre de sortie | En cours |
| 2 | Interface désencombrée (barre haute, Plus, six onglets, aperçu, barre de lecture) | À faire |
| 3 | Scènes et chronologie (plusieurs scènes, pistes, tête de lecture, sauvegarde, annuler/rétablir, bibliothèque) | À faire |
| 4 | Dialogues (plusieurs personnages, voix, émotion et geste par phrase) | À faire |
| 5 | Décors et caméra (cinq décors, zoom, déplacement, coupe, mise au point, zones sûres) | À faire |
| 6 | Son (musiques libres, ducking, effets, licences dans l’application) | À faire |
| 7 | Sous-titres mot par mot et hologrammes déclenchés | À faire |
| 8 | Personnages et comportements (tenues, repos, réfléchir, hésiter, s’étonner, rire) | À faire |
| 9 | Export avancé (préréglages, HD, 60 i/s, fond transparent, lot, modèles de série) | À faire |
| 10 | Qualité et taille (voix hors ligne validées, tests téléphone, version finale) | À faire |

## Étape 1 — export vertical

### Fait (code écrit, non compilé localement : pas de JDK ici)
- Diagnostic : l’export dessinait la scène avec la mise en page de l’écran paysage, puis la réduisait pour tenir dans le cadre. D’où les bandes vides en 9:16.
- `SceneLayout` : une composition par format (`LANDSCAPE` 960×540, `SQUARE` 720×720, `VERTICAL` 540×960), construite par `forComposition`.
- Export (`Stage.drawVideoFrame`) : la composition est choisie par la taille de sortie (`Composition.ofSize`), donc le cadre a exactement le ratio de sortie.
- Aperçu (`Stage`) : cadre de sortie centré et mis à l’échelle dans la scène (`placeFrame`, `outputFrame`). Même fonction de dessin (`drawScreen(canvas, frame, now)`) que l’export. Toucher et bouton de masquage convertis vers le cadre (`viewX`, `viewY`).
- Changement de format : `Stage.formatChanged()` appelé depuis le menu Caméra et le choix d’export.
- Atlas (hologramme) : la voie d’actualisation du personnage suit la composition (colonne gauche/droite en paysage, bande haute en 9:16).
- Test ajouté dans `StudioChecks.exportFormats` : même texte, même instant, trois exports réels HD (720×1280, 720×720, 1280×720), image extraite à 0,5 s, capture de l’aperçu pour chaque format, mesures du contenu.
- Tests adaptés à la nouvelle API (`FramingChecks`) : compositions au lieu des anciens constructeurs ; coordonnées converties vers la vue.

### Résultat du run 47230475361 (commit 2aa04e1) : échec « Test Android 12 »
- Compilation et signature : réussies (étape « Compiler et signer », vérifications ABI/Atlas/HOLO et certificats : réussies).
- Pas d’artefact APK publié : le téléversement n’a lieu qu’après réussite des tests. Journal complet et artefacts « Lectura-comparaison » inaccessibles depuis le bac à sable (EOF) ; diagnostic lu via les annotations du job (API GitHub).
- Six échecs, tous dus au changement de composition (pas à l’export lui-même) :
  - `video-uhd` : contrôle du terminal à droite, obsolète en 9:16 (test autorisé à être contourné).
  - `portrait-allonge` : `defaults` supposait 9:16 sans lire le format courant.
  - `surfaces` : `terminalBodyAt` évalué dans l’en-tête du terminal (corrigé : `bodyTop()`).
  - `video-interface` : point rouge du terminal à y=27,5 absolu au lieu de `termY+27,5`.
  - `quatre-gestes` : zone « à gauche du terminal » sans sens en 9:16 ; mise en page capturée avant le passage en 9:16.
  - `atlas-natif` : la colonne de côté n’existe qu’en 16:9 (bloc exécuté en 16:9, format restauré).
- Corrections dans `08adab9` : tests seulement. Aucun changement de workflow ni de `emulator.sh`.

### Run 47232912237 (commit 08adab9) : échec « Test Android 12 », corrections suivantes
- Résolus : `video-uhd`, `video-interface`, `quatre-gestes`, `portrait-allonge` (défaut vérifié, puis contrôle de cadrage), `surfaces` (même cause).
- Causes des erreurs restantes, lues dans les annotations : `portrait-allonge`/`surfaces` comparaient des coordonnées de composition (540×960) à des dimensions d’écran en dp ; `atlas-natif` mesurait le prisme dans la bande 30–70 % de l’image, qui n’est pas le terminal en 9:16.
- `stockage-voix` : « Contrôle absent ou inactif : Oui » (boîte de confirmation après « effacer partiel »). Le test était vert au run 47212930341 ; sans lien direct avec le cadrage. À surveiller, non modifié.
- Correction dans le commit suivant (tests seulement) : contrôle de cadrage en dimensions de composition ; mesure du prisme dans la bande du terminal de la composition ; format 9:16 appliqué avant la mesure de la mise en page.

### Run 47235071748 (commit a06ef76) : échecs restants, corrigés dans le commit suivant
- `portrait-allonge`, `surfaces` : « Zone tactile distincte du personnage » : `separated` comparait les points des deux zones dans la même bande. Corrigé (personnage comparé dans la bande haute en 9:16).
- `atlas-natif` : « Deux lignes dans la sortie grep » : la planche Atlas tenait dans 20 % de hauteur et était trop petite pour être détectée. Décision : en mode Atlas seulement, 9:16 réserve 30 % à la planche et 50 % au personnage (Classic inchangé : 20 % / 60 %). Lisibilité à vérifier sur le run.
- Test `stockage-voix` : vert à ce run.

### Run 47236978348 (commit c33efbe) : atlas-natif OK ; reste « Permutation Atlas à taille constante »
- Cause : le côté Atlas (colonnes) était testé en 9:16 avec des règles de colonnes. Le réglage de côté est affiché dans toutes les compositions Atlas : le masquer en 9:16 retirerait une fonction existante (test `portrait-court` la vérifie en 320×568). Décision : le côté reste, en 9:16 il déplace le personnage dans la bande pleine largeur (positions 35 % / 65 %), taille inchangée. Déplacement plus léger qu’en 16:9 : à valider par l’utilisateur (options : garder, ou colonne latérale avec personnage plus petit).
- Retrait du texte symétrique en 9:16 (bodyLeft/bodyRight).

### Run 47238824423 (commit 87ea852) : échecs restants
- `portrait-allonge` : « Retour en portrait » : `closePortrait` forcé à `false` depuis l’étape 1. Corrigé : le drapeau est transmis à la composition (aperçu et export), il ne change que les réglages de repli portrait. Décision : la composition ne dépend que du format choisi.
- `tts-local` : « eSpeak NG installé mais aucune voix française locale » (voix absente sur l’émulateur ; déjà vu au run 47210720236, vert au run 47212930341). Hors studio, non modifié.
- Build : « Taille réelle de l’APK signé » = 123 943 714 octets (118,20 Mio) pour ce run. L’empreinte `b6873c…` affichée dans le journal est celle du **certificat** de signature, pas celle de l’APK. APK non publié (téléversement après réussite des tests) : empreinte du fichier APK non disponible.
- Artefacts `Lectura-comparaison` et `Lectura-Android-sources` publiés ; téléchargement depuis le bac à sable impossible (EOF).

### Run 47240480186 (commit de8ec6f) : un seul échec restant
- `portrait-allonge` : « Déplacements horizontal et vertical » : l’assertion mesurait le décalage vertical sur la hauteur de scène (960) alors que le curseur Hauteur/Y se règle sur la bande du personnage (576 en 9:16). Corrigé : `actorLaneBottom()`. Identique en 16:9.
- `rotation-scene`, `atlas-natif`, `studio-paysage`, `mise-a-jour`, `portrait-court` : OK. `tts-local` : OK à ce run (échec précédent instable).

### Run 47242497047 (commit f74ab99) : « Déplacements horizontal et vertical » encore en échec
- Cause : grande silhouette (320 %) : la position X est bornée au bord de la bande (non linéaire). Le test comparait aussi à `old.width` au lieu de la largeur de bande. Corrigé : position X attendue = bornée à la bande (`backdropWidth`, marge 4 %) ; hauteur du texte attendue dans sa bande en 9:16 (20 % de la hauteur). Mêmes valeurs de réglage.

### Run 47244788391 (commit 16de65a) : « La main doit traverser le terminal » (portrait-allonge)
- Cause : contrôle de présentation écrit pour le paysage (la paume doit passer devant le terminal). En 9:16 le personnage est au-dessus du texte : la main reste dans sa bande.
- Corrigé : en 9:16, la paume doit être visible dans la bande du personnage. En 16:9 le contrôle reste inchangé. **Décision de design à valider** : en 9:16 le geste ne traverse pas le texte.
- `tts-local` : échec « eSpeak NG sans voix française » : alterne d’un run à l’autre (échec aux runs 47210720236, 47232912237, 47244788391 ; vert aux runs 47212930341, 47235071748, 47240480186, 47242497047). Non lié au studio. Non modifié.

### Run 47246792219 (commit 9ec5afc) : même échec « La main doit traverser le terminal » : format non 9:16
- Le contrôle est passé en 9:16 seulement si le format l’est. Le format de `portrait-allonge` était 16:9 (laissé par un test précédent) : la main était à gauche du terminal, composition paysage.
- Corrigé : `portrait-allonge` fixe 9:16 en précondition et restaure le format d’origine à la fin.

### Run 47248954929 (commit a94674d) : « Terminal à droite en paysage » (portrait-allonge)
- Téléphone couché avec format 9:16 : l’aperçu affiche le cadre 9:16 centré (voulu). L’assertion « 62 % à droite » ne vaut qu’en 16:9. Corrigée : composition attendue = format courant ; le 62 % reste exigé en 16:9.
- Premier run de ce commit : échec d’infrastructure (sortie 22 au démarrage, aucune étape exécutée) ; relancé sans modification.

### Run 47250756006 (commit 41c14b5) : « On peut agrandir Aïcha en réduisant l’espace HOLO » (portrait-allonge, Atlas)
- En 9:16 la largeur du terminal n’influe pas sur la place du personnage : la limite est la hauteur de sa bande (480 unités en Atlas). Seuil adapté en 9:16 : 75 % de la bande ; 16:9 inchangé.
- Le test `Test Android 12` n’était qu’un libellé de suivi du même run.

### Partiellement fait
- Mode Atlas en 9:16 : le personnage occupe la bande haute, le texte la zone basse ; les réglages de colonne n’ont pas de sens en 9:16. Pas encore vérifié visuellement ni par test dédié. Reste à faire : vérifications Atlas propres à 9:16 (étape 1, point 3).
- Captures de l’export : elles existent dans le code (`apercu-*`, `export-*`) mais l’artefact n’est pas récupérable depuis le bac à sable ; vérification visuelle impossible à ce stade.

### Non fait
- Décor (`Decor.export`, base fixe 380×740) et Aïcha (`paintBackdrop`) : branchement sur la composition pas encore fait (étape 1, point 2 ; à vérifier sur le rendu réel).
- Vérification visuelle de la zone de texte 9:16 au-dessus des 20 % réservés : seulement mesurée (contenu jusqu’à 80 % de la hauteur dans l’export test).

### En cours
- Nouveau run sur la branche de travail après correction des tests.

### Reste à faire
- Relever le résultat du run, son artefact APK (taille, empreinte), les captures.
- Rapport de fin d’étape 1 ; attendre validation avant l’étape 2.

### Dernière version signée
- Aucune pour l’étape 1 à ce jour. Dernière APK signée connue : run `47212930341` (artefact `Lectura-Android-API31+`, 118 754 121 o dans l’archive d’artefact ; étape précédente, défaut de mise en page non corrigé).

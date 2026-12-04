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

Statut : **compilé et signé, tests verts ; en attente de validation utilisateur.** Aucune fonction de l’étape 2 n’a été commencée.

### Fait
- Une composition par format : 9:16 = 540×960, 1:1 = 720×720, 16:9 = 960×540 (`SceneLayout.Composition`). Le cadre de sortie est mis à l’échelle uniformément vers HD ou UHD : aucune bande.
- Aperçu = cadre de sortie exact, centré dans la scène (`Stage.placeFrame`). Aperçu et export utilisent la même fonction de dessin (`drawScreen`) et la même mise en page (`forComposition`) : pas de flux d’export parallèle. Export toujours par `MainActivity.record()` / `ExportUi`.
- 9:16 : personnage (et hologramme) dans les 60 % du haut ; texte dans la zone basse, entre 60 % et 80 %, au-dessus des 20 % réservés à l’interface TikTok.
- 1:1 : personnage à gauche, texte à droite. Atlas : le côté permute personnage et texte.
- 16:9 : répartition paysage inchangée.
- Atlas en 9:16 : planche à 30 %, personnage à 50 % (Classic : 20 % / 60 %).
- Test ajouté `StudioChecks.exportFormats` : même texte, même instant, trois exports HD réels, image extraite de chaque vidéo, aperçu capturé pour chaque format.
- Tests `FramingChecks`, `AtlasChecks`, `DeviceChecks`, `VideoQualityChecks` adaptés aux compositions (voir « Décisions »).

### Partiellement fait
- Mode Atlas en 9:16 : fonctionne dans les tests (`atlas-natif`, `atlas-personnage`, `portrait-court`, `portrait-allonge`) ; vérification visuelle non faite (captures non récupérables).
- Côté Atlas en 9:16 : le personnage se déplace dans la bande pleine largeur, taille inchangée, déplacement plus léger qu’en 16:9 (grand personnage). **À valider.**
- Côté Atlas en 1:1 : implémenté, non couvert par un test dédié.

### Non fait (et pourquoi)
- Vérification visuelle des images : les artefacts de capture (`Lectura-comparaison`) et l’APK ne se téléchargent pas depuis le bac à sable (erreur EOF). Les captures `apercu-vertical`, `apercu-carre`, `apercu-paysage`, `export-vertical`, `export-carre`, `export-paysage` sont produites par le test ; leur contenu n’a pas été relu.
- `Decor.export` : code mort (aucun appel), laissé en place (aucune fonction retirée). Le décor de l’export passe par le cadre de la composition (`backdropWidth/Height`).
- Aïcha (`AichaStage.paintBackdrop`) : reçoit déjà le cadre de la composition ; rendu non vérifié visuellement.
- Test sur appareil réel : non fait (émulateur API 31 seulement).

### Décisions
- Dimensions virtuelles figées (voir ci-dessus). Pas de remplissage : taille APK non modifiée pour atteindre un objectif.
- Curseurs de cadrage Largeur/Hauteur actifs dans chaque format. Valeurs par défaut propres au format : 9:16 = 88 % / 100 % ; 1:1 = 46 % / 88 % ; 16:9 = 62 % / 100 %.
- `closePortrait` (téléphone allongé) est transmis à la composition : il ne change que les réglages de repli portrait ; la composition ne dépend que du format choisi.
- Côté Atlas conservé dans tous les formats (retirer le réglage en 9:16 aurait supprimé une fonction existante, vérifiée par `portrait-court`).
- Geste de présentation en 9:16 : la main reste dans la bande du personnage (pas de traversée du texte). **À valider.**

### Tests
- Run `47254430019` (commit `4cecc58`) : **succès**. Étape `Test Android 12` : succès. Tests de fonctionnalité visibles dans les annotations (`LECTURA_OK`) : `atlas-natif`, `atlas-personnage`, `estelle-auto-en-avion`, `kokoro-en-avion`, `mise-a-jour`, `portrait-allonge`, `portrait-court`, `rotation-scene`, `siwis-piper-en-avion`, `studio-paysage`.
- Compilation, signature, vérification des ABI et des certificats : succès.
- Non exécutés : tests sur téléphone réel ; tests d’autres versions d’Android (le workflow n’exécute que l’API 31).
- Instabilité connue hors studio : `tts-local` (voix eSpeak absente sur l’émulateur) échoue un run sur deux environ ; non modifié.

### Dernière version signée
- Run : https://github.com/initDV/Lectura/actions/runs/47254430019 — commit `4cecc58`.
- Artefact : `Lectura-Android-API31+` (ID 15801774708, archive 118 755 864 octets).
- APK : `Lectura.apk`, **123 943 714 octets (118,20 Mio)**, SHA-256 `bbade0767e377a604e1945c5915952b9f966b4fd0d13b2df4c5f74641f68bad6`.
- Certificat : même empreinte qu’aux versions précédentes (`b6873c0f…`, vérifiée par le workflow) ; versionCode = numéro du run (`GITHUB_RUN_NUMBER`).
- Précédente version signée de référence : v1.1.6 publique (`versionCode` 67).

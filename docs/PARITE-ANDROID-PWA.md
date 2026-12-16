# Parité Android / PWA — cadrage, vidéo et Estelle

Ce relevé distingue le code de travail de la version Android publiée. Il ne met pas à jour `versionName` ni les liens de release.

## Cadrage Atlas

Android expose `cotePersonnage` (`gauche` / `droite`) dans `FramingPanel` et calcule la colonne restante, l’échelle, la course horizontale et la marge dans `SceneLayout`. La PWA offre maintenant le même réglage dans la feuille de cadrage Atlas ; le choix est enregistré dans `cadrageAtlas`. `cadreAtlas` place HOLO du côté opposé et réserve à l’acteur la colonne restante. Le trait latéral et la projection changent aussi de côté dans la scène, les captures PNG et la vidéo.

La géométrie Web suit la règle native de `SceneLayout` : acteur ajusté à la colonne disponible, marges, déplacement horizontal borné et centrage vertical. Les tests vérifient les deux côtés, les extrêmes de taille/cadrage et le rendu de capture.

## Export vidéo HD / 4K

Android choisit HD (1280 × 720) ou UHD (3840 × 2160), avec l’orientation correspondante. La PWA conserve ces dimensions en HD et demande 3840 × 2160 ou 2160 × 3840 en UHD. Elle règle le débit à 1,2 Mb/s en HD et 20 Mb/s en UHD, et limite le redessin de la scène à 30 images/s pendant l’enregistrement.

**La résolution UHD n’est pas une garantie d’encodage 4K sur le Web.** `MediaRecorder`, les codecs et la mémoire dépendent du navigateur et de l’appareil ; la vérification doit se faire sur des appareils réels. Si la création ou la finalisation UHD échoue, la PWA propose de relancer la scène en HD. Le menu rappelle également comment revenir en HD. L’export vidéo n’est pas inclus dans les tests unitaires comme capacité matérielle.

## Estelle progressive — pas de parité dans la PWA

L’option Android `lectureProgressiveEstelle` est explicite et désactivée par défaut. `ProgressivePlayback.eligible` la limite à Estelle, au mode non silencieux/non importé et à une vitesse de 1×. `AudioPreparation` transmet à `Hd.synth` un préfixe PCM propre à Estelle ; le lecteur démarre quand la synthèse a fourni au moins trois phrases et environ six secondes exploitables, puis attend si la lecture rattrape le rendu. La recherche, le changement de vitesse et les exports attendent le WAV complet.

La PWA ne propose pas le moteur Estelle : ses moteurs actuels sont Web Speech et Piper (`src/modules/voice/engine.js`). La synthèse Piper n’est pas progressive : `PiperEngine.synthesize` génère toutes les phrases dans un tampon PCM complet ; `sourcePiper` encode ensuite un WAV et ne remet l’audio à `AudioEngine` qu’après la synthèse intégrale. `prewarm` met quelques phrases en cache, mais ne diffuse aucun préfixe au lecteur.

Il ne s’agit donc pas d’une simple option à recopier. Une parité exigerait un moteur et un lecteur PCM progressifs côté Web, avec une timeline publiée au même rythme que les données, une horloge stable pour les lèvres et les sauts, pause/annulation/fin de flux robustes, et une piste audio exploitable par l’export vidéo. À traiter comme un chantier distinct ; la parité Estelle n’est pas annoncée pour cette mise à jour.

## Version et diffusion

La landing conserve les liens vers la release publique v1.1.6 tant qu’un APK final de la prochaine version n’a pas été inspecté. Le chiffre total de l’Atlas n’est pas utilisé comme preuve de publication. Le dossier APKPure est préparé en brouillon ; l’APK candidat, ses empreintes, les essais sur appareil et de nouvelles captures restent des prérequis. Voir [`distribution/apkpure/README.md`](../distribution/apkpure/README.md).

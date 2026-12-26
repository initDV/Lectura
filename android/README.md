# Lectura Android

Application Android native (`io.github.initdv.lectura`), à partir d’Android 12 (API 31).
L’APK n’embarque ni navigateur ni copie du site : vues et dessin Android, voix de
l’appareil ou Pocket TTS, Kokoro/Sherpa-ONNX et Piper en natif, codecs Android pour la vidéo.

Tous les parcours sont accessibles dès l’installation, sans compte, achat ni clé
produit : [sept personnages](../docs/AICHA-PWA.md), 38 poses, personnalisation du terminal et des mots-clés,
sous-titres SRT/VTT, capture PNG et export vidéo avec « Mes vidéos ». Les cinq
lectrices utilisent le dessin SVG commun et un rig natif ; les deux robots
conservent leur rendu. Un personnage retiré est remplacé à l’écran par Robot
Lectura, sans modifier le projet, son texte ou ses médias.

## Voix locales et animation

Dans **Réglages → Voix Lectura HD hors ligne**, télécharge **Estelle** ou **Siwis · Kokoro**. Aucun modèle n’est installé automatiquement. Les packs publics à empreinte fixe sont téléchargés par HTTPS ; le fichier partiel peut être repris, il n’apparait pas comme une voix disponible. Le Piper d’origine reste installable depuis le catalogue Pages en lecture seule.

| Voix | Téléchargement | Stockage du modèle installé |
|---|---:|---:|
| Estelle (Pocket TTS français, appareil 64 bits) | 193,6 Mo | 403,1 Mo |
| Siwis (Kokoro v1.0 INT8 via Sherpa-ONNX) | 132,4 Mo | 142,4 Mo |

Tailles en millions d’octets, hors caches. Pendant l’installation, il faut en plus pouvoir garder l’archive (environ 622 Mo libres pour Estelle en comptant une réserve de sécurité). Pour le mode **Automatique**, en français, la priorité est Estelle, puis Siwis et Tom de Piper **s’ils sont déjà installés**, enfin une voix système locale. Kokoro se choisit explicitement. Une voix choisie auparavant dans un projet reste inchangée ; le bouton **Utiliser cette voix** permet d’y passer à Estelle. Aucun compte, téléchargement implicite ni voix système réseau.

Le terminal garde le texte exact. Une préparation locale génère l’audio à 1×, y compris pour les voix système compatibles avec `synthesizeToFile`. Estelle et Kokoro lisent les propositions d’une phrase ensemble, sans redémarrer la synthèse à chaque virgule. Siwis douce (Piper) conserve sa diction et son rythme. La vitesse du lecteur change aussi la durée des silences. Un fichier audio importé n’est pas retouché. Voir [la recette de diction et les voix à comparer](../docs/VOIX-FR.md#estelle-et-kokoro-sur-android).

### Choisir quand Estelle commence à lire

Dans **Réglages → Voix → Lecture progressive avec Estelle**, active ou désactive
le départ anticipé. Le choix est mémorisé sur cet appareil. **Désactivé par défaut** :
la préparation complète reste le comportement habituel. Activé, à **1×**, Estelle
peut commencer dès qu’au moins trois phrases et six secondes d’audio sont prêtes,
si le rythme de synthèse le permet. Le lecteur attend une nouvelle avance s’il
rattrape la synthèse. Un texte trop court, un audio déjà préparé ou une autre vitesse
utilise la préparation habituelle. Les autres voix et les fichiers audio importés
ne sont pas concernés. La pause et l’arrêt fonctionnent pendant la préparation ;
la recherche, le changement de vitesse en cours de lecture et les exports attendent
le fichier complet. Les lèvres d’Aïcha suivent la position du PCM, avec la même
ouverture avant et après cette finalisation. Un silence réel n’entraîne pas de
mouvement de parole ; réduire le gain d’écoute ne réduit pas l’ouverture des lèvres.

L’interrupteur fonctionne avec **Estelle standard**, sans téléchargement supplémentaire.
Dans **Voix Lectura HD hors ligne → Estelle**, le bouton **Importer la variante INT8 (ZIP)**
permet aussi d’essayer le [graphe expérimental testé dans le banc](https://github.com/initDV/Lectura/actions/runs/46504970968/artifacts/15420231252).
Extrais le ZIP d’artefact Actions, puis sélectionne son fichier `Estelle-banc-int8.zip`
sans l’ouvrir. L’application vérifie l’archive et le graphe ; elle conserve les poids
standard. Les deux modes utilisent la même variante installée ; **Revenir à Estelle
standard** ne retire que le graphe INT8. Kyutai Pocket TTS et Estelle (CC BY 4.0),
conversion ONNX par Okuvia, quantification dynamique INT8 par Lectura.

En **Auto**, les expressions prennent en compte le contexte (par ex. « Bravo ! » → enthousiasme), la ponctuation et les négations. Inclinaisons, gestes de bras et de regard, anticipation avant la fin d’une question, retours au calme : les gestes sont lus sur la même horloge que l’audio. Les limites de fragments sont mesurées ; les positions des mots sont estimées lorsque le moteur n’en fournit pas. Les poses manuelles, le réglage d’expressivité et le mode d’animations réduites gardent la priorité.

## Installer un APK de test

Dans **Actions → Lectura Android**, ouvrir l’exécution correspondant au commit et
prendre l’artefact `Lectura-Android-API31+`. Le ZIP contient `Lectura.apk` : l’extraire
avant d’ouvrir l’APK sur Android. Selon le téléphone, Android demandera d’autoriser
l’installation par le gestionnaire de fichiers. Autre possibilité :

```sh
adb install -r Lectura.apk
```

À partir de la phase 0, seuls les APK signés avec le **certificat permanent**
sont publiés. Pour configurer la CI et sauvegarder ta clé, voir
[la procédure de signature](../docs/ANDROID_SIGNATURE.md). GitHub ne permet pas
de récupérer le contenu des secrets après les avoir enregistrés.

Les anciens APK de test ont des certificats différents. Si Android refuse un
remplacement, **ne désinstalle pas l’application actuelle** pour contourner ce
refus : tu perdrais son stockage privé. Teste le premier APK de la nouvelle série
sur un émulateur ou un autre appareil. Les APK suivants de la série utilisent
la même clé. Si tu as installé une version permanente (21 ou 25, par exemple), installe la mise à jour
par-dessus, sans désinstaller. Les anciens champs d’activation sont supprimés à
l’ouverture, sans modifier les projets ni les médias. La signature APK et les notices
MIT/OFL/LGPL des composants sont conservées.

## Compiler

Requis : JDK 21, Node ≥ 20, Python 3 + `fonttools` et `brotli`, Android SDK (`ANDROID_HOME`,
plate-forme 37 / outils 37.0.0), `curl`, `unzip`. Les commandes de la CI sont dans
[`.github/workflows/android.yml`](../.github/workflows/android.yml). L’AAR ONNX
Runtime Android 1.24.3 peut être fourni localement :

```sh
export LECTURA_ORT_AAR=/chemin/onnxruntime-android-1.24.3.aar
# Runtimes supplémentaires du build complet. Garder le dossier hors du dépôt.
export LECTURA_VOICE_DEPS=/chemin/voice-runtime
bash android/fetch-voice-runtimes.sh "$LECTURA_VOICE_DEPS"
# Facultatif : catalogue réel Pages, seul le JSON sera incorporé à l'APK.
export LECTURA_HD_INDEX=/chemin/models-index.json
bash android/build.sh --check
```

`--check` compile l’application et l’instrumentation sans signer ni laisser
d’APK. Sans `LECTURA_ORT_AAR`, le moteur HD n’est pas compilé dans l’APK. Le
catalogue de secours est interrogé à la demande ; aucun `.onnx` n’est incorporé.
Sans `LECTURA_VOICE_DEPS`, Kokoro n’est pas disponible dans ce build local.
Pour produire l’APK, retirer `--check` et configurer la clé locale comme décrit
dans [la procédure de signature](../docs/ANDROID_SIGNATURE.md). Aucun repli sur
une clé de débogage.

### Recompiler avec le cœur LAME fourni ou modifié

Décompresser `Lectura-Android-sources`, puis les archives `lectura.tar.gz` et
`lamejs.tar.gz`. Depuis le dossier des sources Lectura, régler
`LECTURA_LAME_SRC` sur le dossier `lamejs-…/src/main/java` (qui contient `mp3/`
et `mpg/`), conserver les notices de licence et lancer le build ci-dessus. Sans
cette variable, le script télécharge la révision LAME épinglée. Le build est à partir
des sources, sans dépendance à une clé privée de l’auteur pour relier le cœur.
Pour reconstruire uniquement **Essai vidéo**, les deux archives sont dans
`sources/` du kit. Utiliser `bash android/build.sh --video-qa` avec une clé
locale de test, pas celle de distribution. Voir [le workflow du kit](../.github/workflows/android-video-telephone.yml),
[les notices Android](licenses/COMPOSANTS.md) et [l’audit](../docs/ANDROID_PARITE.md).

## Cadrer la scène

En Classic, le terminal reste à droite, derrière le personnage, même en portrait. Atlas garde sa disposition propre. Le dock reste visible avec les commandes Lire/Pause, Arrêter, volume, muet et plein écran. Quand Estelle est utilisée, son gain d’écoute est aussi réglable ici et dans **Paramètres → Voix**.

Ouvre **Scène** pour régler la **Taille du personnage** (55 à 400 %), le zoom du cadre, ses positions X/Y, les dimensions du terminal ou de l’espace HOLO, le fond et la lumière. Le cadrage est conservé sur l’appareil, indépendamment du projet. **Réinitialiser le cadrage** revient aux valeurs adaptées à l’écran et au mode. **Avancé → Capturer l’écran** masque les commandes ; un double appui sur le plateau les réaffiche. Le plein écran est indépendant de cette présentation.

Dans Atlas, les commandes **Personnage à gauche** et **Personnage à droite**, en haut du panneau **Scène**, permutent le personnage et le cadre du texte/HOLO. À 400 %, la figure reste dans sa colonne ; pour l’agrandir, réduis la largeur de l’espace HOLO. Dans **Scène → Mouvements du personnage**, choisis **Calmes**, **Normaux** ou **Vifs**. Le choix est conservé dans le projet et s’applique sans redémarrer la lecture. Avec Aïcha, essaie « Voici le chemin. D’abord, regarde devant toi. Deux options s’offrent à nous. Bravo, on a trouvé ! ». Les gestes s’appuient sur les phrases et les émotions automatiques ; l’app respecte les animations réduites de Lectura et du téléphone.

Le PNG et la vidéo reprennent le plateau, sans menus ni voyant REC. Si le format est différent, la scène est centrée sans étirement. La vidéo suit les ajustements en cours de prise.

## Vérifier

La compilation de contrôle ne nécessite aucune clé. La recette **Lectura Android**
est lancée manuellement sur la branche de travail et utilise le certificat permanent.
Elle installe la v1.1.6 distribuée, y enregistre des données puis installe le candidat
par-dessus sans réinitialisation. Avec `predecessor_run`, elle répète aussi ce test
sur le candidat signé de référence. Aucun APK n’est archivé si la recette échoue.

Le workflow produit, séparément de l’APK distribué, un APK d’instrumentation signé
avec la même clé. Il installe puis exerce l’APK réel sur une image Android API 31
KVM. Le rapport `Lectura-comparaison` contient les résultats, les certificats publics,
l’empreinte de l’APK et `atlas/lectura-atlas.mp4`, contrôlé par SHA-256 après transfert.
Les images `atlas/atlas-mp4-hologramme-2-3s.png` (phrase activée) et `atlas/atlas-mp4-sans-holo-*.png`
(sans choix) sont extraites sur l’émulateur. La recette `atlas-en-avion` doit rendre les 10 117 fiches du candidat (10 000 historiques et 117 Atelier), retrouver le
texte après la planche et décoder une piste audio non muette du MP4. Seule
l’instrumentation écrit ses preuves dans `Android/media`, lisible par ADB sans root.
Le [format par paquets](../docs/ATLAS-PAQUETS.md) sépare les données du répertoire
et du calage. Les fichiers JSON restent sous 500 000 octets, sans relever la limite
de lecture native de 4 000 000 octets.
Une fois ces preuves récupérées, les données de l’émulateur sont remises à zéro
pour la recette distincte d’une installation vierge en mode avion.
Les tests de codecs utilisent un son synthétique connu ; ils ne prétendent pas
vérifier une app tierce ou tous les codecs de tous les téléphones. Les vérifications
visuelles ne sont pas un test d’égalité : consulter les captures et les métriques.

La CI teste aussi une installation vierge en mode avion et un redémarrage après
un téléchargement réel des voix. Dans l’app, **À propos → Licences · Atlas**
affiche les crédits sans connexion ; **À propos → Catalogue Atlas** ouvre le classement et les dessins embarqués.

Pour valider l’Atlas sur un vrai appareil sans télécharger de voix, suivre la
[recette sur téléphone](../docs/ATLAS-RECETTE-TELEPHONE.md) et son témoin WAV/SRT.

Pour les voix, sur un téléphone : télécharge une voix dans **Réglages → Lectura HD**, puis coupe
le Wi‑Fi et les données en activant le mode avion. Relance Lectura, sélectionne
la voix HD dans la scène et lis un nouveau texte. Essaie aussi une voix système
locale et un fichier audio.

### Enregistrer en HD ou en 4K (Android)

Dans **Scène → Vidéo**, choisis le format **16:9** ou **9:16**, puis la **Résolution de la
vidéo**. La **HD** (720p) reste le réglage initial ; la **4K UHD** donne
**3840 × 2160** en paysage ou **2160 × 3840** en portrait. Le choix est mémorisé
et ne change ni l’aperçu ni le PNG. Appuie sur **Enregistrer la vidéo** en haut du
panneau **Scène**. Si nécessaire, Lectura prépare l’audio complet (annulable)
avant de démarrer. Si tu as lancé explicitement l’aperçu sans son, la prise peut
rester muette. La vidéo repart du début et dessine la scène à sa résolution de sortie. Si les proportions du format choisi et de la scène
à l’écran diffèrent, des marges de la couleur du fond préservent le cadrage
sans étirer l’image. L’enregistrement vise 30 i/s selon les performances de
l’appareil.

La 4K nécessite un encodeur qui accepte la résolution dans l’orientation
choisie. Lectura essaie les codecs du téléphone à la même résolution, en
privilégiant les encodeurs matériels en 4K (AVC ou HEVC pour MP4, VPx pour WebM).
Si aucun ne démarre, un message indique la résolution refusée et permet de
sélectionner la HD. Il n’y a pas de retour automatique en HD. Après **Scène → Arrêter l’enregistrement**, le panneau indique la
finalisation au lieu de proposer une nouvelle prise. Au téléchargement et dans
**Mes vidéos**, les nouvelles prises affichent dimensions, durée et codecs
vérifiés, ainsi qu’une cadence moyenne calculée sur les horodatages du fichier
si au moins une seconde est mesurable. Ce chiffre ne garantit pas une cadence
régulière à 30 i/s. Les anciens exports restent lisibles sans ces détails.

Le son d’un fichier importé ou d’une voix Lectura HD, le téléchargement, le
partage et **Mes vidéos** restent disponibles. Prévois plus d’espace en 4K :
le téléchargement de la vidéo et la copie facultative dans **Mes vidéos**
sont distincts (la médiathèque garde sa limite totale de 150 Mio).

Pour vérifier la résolution, le son et la cadence sur un appareil réel sans
remplacer Lectura, utiliser le [kit vidéo pour téléphone](../docs/VIDEO-RECETTE-TELEPHONE.md).
L’APK d’essai est une installation séparée, pas une mise à jour de distribution.

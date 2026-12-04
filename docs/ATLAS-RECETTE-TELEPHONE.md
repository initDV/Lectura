# Essayer l’Atlas sur un vrai téléphone Android

**Durée : environ 8 minutes**, hors téléchargement. Ce test porte sur le pilote à 1 200 fiches et ne requiert ni voix HD, ni compte dans Lectura, ni débogage USB. La recette signée a déjà réussi sur émulateur ; elle ne valide pas les codecs, la mémoire ou la fluidité d’un téléphone réel.

## À préparer

- Un **Android 12 ou plus récent**, de préférence un appareil de test avec assez de place libre. Ne pas remplacer l’application de travail si ses projets et audios ne sont pas sauvegardés. S’il y a un refus de signature ou de version, **ne pas désinstaller** l’application existante pour forcer l’essai : son stockage privé serait perdu.
- [L’APK de test signé #78](https://github.com/initDV/Lectura/actions/runs/46272743335/artifacts/15315590701) (*Lectura-Android-API31+*, connexion GitHub si demandée). Extraire `Lectura.apk` du ZIP. Candidat `706626a`, `versionCode 78`, SHA‑256 de **l’APK extrait** : `3534937e857910dc9b4345b5a2344fcec1469cb0593c8a95fd29a379f02271bf`. Ce n’est pas l’APK public.
- Extraire `essai-atlas.srt` et `essai-atlas.wav` du **kit Lectura Atlas** sur le téléphone, par exemple dans **Téléchargements**. Le WAV est un témoin parlé de 23 secondes, pas une voix téléchargée par l’appli. Les deux fichiers sont prévus pour fonctionner ensemble. On peut [les régénérer](#rejouer-la-préparation-du-kit-et-la-mesure-web) depuis ce dépôt.

## En mode avion

1. **Installer et rouvrir.** Ouvrir l’APK extrait. Noter le temps de la confirmation Android à la fin de l’installation, séparément du téléchargement. Fermer Lectura, passer en **mode avion avec Wi‑Fi coupé**, puis relancer. Noter le modèle, la version Android et, dans les paramètres système de Lectura, l’espace utilisé par l’application, ses données et son cache. Ne rien effacer.
2. **Vérifier le répertoire.** Ouvrir **Menu → À propos → Catalogue Atlas** : la liste indique 1 200 fiches. Choisir **Animalier**, chercher `python regius`, puis ouvrir **Python royal**. Le dessin et la description doivent s’ouvrir sans réseau. Noter si la première page arrive en moins d’une seconde, entre une et trois secondes, ou au-delà, et si le retour à la scène répond normalement.
3. **Importer et lire.** Dans un projet neuf : **Menu → Importer .srt / .vtt** (`essai-atlas.srt`), puis **Importer un fichier audio** (`essai-atlas.wav`). Activer **Menu → Atlas** si nécessaire, puis **Lancer** (pas « Aperçu sans son »). Garder la vitesse à 1×. Vérifier la séquence ci-dessous. Vers 6 s, mettre en pause puis essayer **+5 s** et **−5 s** : le texte puis le prisme reviennent dans le même cadre. Régler le son si nécessaire.
4. **Exporter et relire.** En pause sur le prisme, faire **Menu → Capture PNG** et ouvrir le fichier. Pour la vidéo, choisir **9:16, HD (720 × 1280)**, puis **Menu → Enregistrer la vidéo**. L’enregistrement repart du début. Attendre la fin, choisir **Télécharger** dans la section **MP4** et garder la vidéo dans **Mes vidéos**. Toujours en avion, ouvrir le fichier et vérifier que le prisme, le retour au texte, le python et **le son** sont présents. Si seul WebM est proposé, noter le format et l’appareil : le MP4 reste non validé sur ce modèle.
5. **Persistance.** Enregistrer le projet témoin depuis **Menu → Enregistrer**, quitter puis relancer Lectura et rouvrir le projet depuis **Projets**, toujours sans réseau. Le texte et le WAV doivent être présents. Réactiver ensuite la connexion si besoin.

| Temps indicatif (à 1×) | Ce qui doit apparaître |
| --- | --- |
| 0–9 s | Prisme : rayon blanc puis spectre de couleurs |
| 9–13 s | Texte dans le même cadre |
| 13–18 s | Python royal |
| 18–23 s | Texte seul : « page web » sans adaptation aux écrans n’appelle pas de planche |

## Résultat à noter

```text
Téléphone / Android :
APK 78 / copie d'essai ou mise à jour :
Installation ≈ … s ; espace appli / données / cache :
Répertoire (délai approximatif, dessin chargé) :
Séquence prisme → texte → python → texte, pause et sauts : OK / non
PNG visible ; vidéo (format, son, séquence) :
Projet et WAV rouverts hors ligne : OK / non
Blocage, message exact ou étape à refaire :
```

Un crash, une perte de données, une planche manquante sans réseau ou un MP4 muet doit être expliqué avant publication. Un délai approximatif n’est pas une mesure de mémoire. **Facultatif** pour un testeur déjà équipé d’ADB : relever la ligne `TOTAL PSS` sur la scène au repos, répertoire ouvert et pendant l’export avec `adb shell dumpsys meminfo io.github.initdv.lectura`. Relever le nombre seul et l’état de l’app, sans transmettre de journaux privés, de fichiers personnels ni d’identifiant de l’appareil. Ne pas prendre une mesure si le processus n’est pas lancé.

## Rejouer la préparation du kit et la mesure Web

```sh
# Node ≥ 20. eSpeak NG, utilisé uniquement pour la voix témoin locale (GPL-3.0-or-later).
travail=$(mktemp -d)
npm install --prefix "$travail" --no-save --ignore-scripts espeak-ng@1.0.2
node tools/atlas-essai-telephone.mjs artifacts/atlas-telephone/kit \
  "$travail/node_modules/espeak-ng/dist/espeak-ng.js"

# Avec Playwright et Chromium disponibles. Un ou deux dossiers de build.
npm run build
PLAYWRIGHT_MODULE=playwright node tests/atlas-installation.browser.mjs \
  artifacts/atlas-telephone/installation-web.json dist
```

Le test Web sert le build en gzip sous `/Lectura/`, limite le débit de toutes les réponses à **125 000 o/s** (1 Mbit/s) avec un délai minimum de **120 ms par requête** et mesure le premier contrôle par le service worker. Trois profils neufs par build par défaut ; `ATLAS_OCTETS_SECONDE`, `ATLAS_LATENCE_MS` et `ATLAS_PASSAGES` permettent de répéter avec un autre profil. Il coupe ensuite le serveur pour le navigateur et vérifie la recherche et le dessin après réouverture. Le poids transféré ne compte ni les en-têtes HTTP ni les voix et codecs à la demande. L’estimation du cache Chromium n’est ni une mesure sur Pages ni une mesure de RAM sur Android.

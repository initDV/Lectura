# Mesurer l’export HD et 4K de Lectura sur téléphone

**Statut : à passer sur un Android physique ARM64 (Android 12 ou plus récent).** La CI prépare le kit depuis un commit identifié. Elle vérifie sur émulateur x86_64 que l’APK de test peut cohabiter avec la v1.1.6 publique, que l’export HD reste lisible hors ligne et que le contrôle UHD produit un fichier natif ou un refus explicite. Elle ne valide ni une vidéo 4K sur téléphone ni ses 30 i/s.

## Préparer le téléphone

1. Télécharger l’artefact **Lectura-Kit-Telephone-Test-Uniquement** d’un passage vert du [workflow vidéo téléphone](https://github.com/initDV/Lectura/actions/workflows/android-video-telephone.yml) (connexion GitHub si demandée) et l’extraire. `CANDIDAT.txt` indique le commit, le lien CI et le certificat de test. Sur ordinateur, `sha256sum -c SHA256SUMS` depuis le dossier extrait vérifie son contenu. `sources/` contient les archives Lectura et LAME ; la recette de recompilation est dans `Lectura/android/README.md` dans l’archive.
2. Installer **`Lectura-Essai-video.apk`**, puis ouvrir **Lectura · Essai vidéo**, pas **Lectura**. Son identifiant `io.github.initdv.lectura.videoqa` et son stockage de projets sont distincts de l’app publique. Ne pas désinstaller ni remplacer Lectura. Si Android refuse une mise à jour d’un ancien **Essai vidéo**, utiliser un appareil de test sans cette variante, ou sauvegarder ses fichiers et ne retirer que cette variante. Chaque kit est signé avec sa propre clé de test. Ce n’est pas une mise à jour de distribution.
3. Mettre `essai-atlas.srt` et `essai-atlas.wav` dans **Téléchargements**. Prévoir au moins 1 Go libre. Passer en **mode avion**, Wi-Fi coupé, puis relancer Essai vidéo. Noter le modèle, la version Android, l’espace libre et le build affiché dans **À propos**. Le WAV témoin contient cinq phrases, dure **23,089 s** et remplace la synthèse vocale. Ne pas installer de voix pour cet essai.

## Faire les quatre prises (environ 10 minutes)

- Dans un projet d’essai neuf : **⋮ → Importer .srt / .vtt** (`essai-atlas.srt`), puis **Importer un fichier audio** (`essai-atlas.wav`). Choisir **Aïcha**, laisser **Atlas désactivé** (Classic), le cadrage par défaut et la vitesse à **1×**. **Lancer** la scène et confirmer qu’on entend le témoin et que le texte avance. Mettre la lecture en pause dans la scène, sans passer à l’aperçu silencieux.
- Pour chaque ligne, orienter d’abord le téléphone, puis choisir le **format** et la **Résolution de la vidéo** dans **Scène → Vidéo**. Appuyer sur **Enregistrer la vidéo** en haut de **Scène** : la prise repart au début. La laisser se terminer naturellement, sans pause, rotation, réglage ni passage en arrière-plan. Attendre l’offre de téléchargement. Choisir **Télécharger** sur la ligne MP4 ou, si le téléphone utilise VPx/Opus, WebM. Les originaux sont dans `Movies/Lectura`. Donner à chaque prise un nom distinct en gardant son extension ; ne pas la réencoder dans la galerie ou une messagerie.

| Prise | Orientation / format | Résolution attendue | Nom de copie |
| --- | --- | --- | --- |
| 1 | Portrait · 9:16 | HD · 720 × 1280 | `hd-portrait` |
| 2 | Paysage · 16:9 | HD · 1280 × 720 | `hd-paysage` |
| 3 | Portrait · 9:16 | 4K UHD · 2160 × 3840 | `4k-portrait` |
| 4 | Paysage · 16:9 | 4K UHD · 3840 × 2160 | `4k-paysage` |

Relire chaque fichier hors ligne. Noter le format, le son (jusqu’à « Voici la fin du test »), le cadre, la lisibilité et l’absence de bouton ou de voyant REC dans l’image. Un fichier WebM valide cette combinaison résolution/codec, **pas** le MP4. En cas de refus 4K, conserver une capture avec la résolution demandée, puis vérifier que le bouton **Utiliser la HD** permet un nouvel essai HD. Noter le refus séparément : un PNG 4K ou le fichier HD de secours n’est pas une vidéo 4K. Si l’enregistrement échoue autrement, noter le message exact et le moment de l’échec.

Facultatif, hors des mesures : à environ 3,2 s, mettre en pause et tourner portrait → paysage → portrait. Vérifier que le bouton **Scène** reste entier et que la lecture reprend au même point. Activer ensuite **Atlas** pour une prise de charge séparée (ne pas la mélanger aux résultats Classic) ; `etapes.json` donne les repères prisme → texte → python → texte.

## Vérifier les fichiers sur ordinateur

Copier les originaux par USB ou par un transfert sans réencodage. Depuis le dossier du kit, avec Python 3, FFmpeg et FFprobe dans le `PATH` :

```sh
python3 mesurer.py hd-portrait.mp4 --qualite hd --ratio 9:16 > hd-portrait.json
python3 mesurer.py hd-paysage.mp4 --qualite hd --ratio 16:9 > hd-paysage.json
python3 mesurer.py 4k-portrait.mp4 --qualite 4k --ratio 9:16 > 4k-portrait.json
python3 mesurer.py 4k-paysage.mp4 --qualite 4k --ratio 16:9 > 4k-paysage.json
```

Adapter l’extension si l’export est WebM ; ne pas analyser un fichier de secours à la place d’un refus. Le résumé de la vidéo dans Lectura (dimensions, durée, codecs et cadence moyenne quand elle est mesurable) aide à repérer la bonne prise. Il ne remplace pas l’analyse indépendante. Le script vérifie les deux dimensions codées sans rotation de conteneur, le décodage des deux pistes, une piste audio non silencieuse et les PTS (horodatages de présentation) des images strictement croissants. Il rapporte le SHA‑256, les codecs, la durée audio décodée, la crête, le nombre d’images, la cadence `(images − 1) / (dernier PTS − premier PTS)` et les intervalles p95/max. La cadence déclarée dans le conteneur est informative seulement.

**Critère de cette recette pour « environ 30 i/s »** : au moins 10 s entre le premier et le dernier PTS, 29–31 i/s mesurées, intervalle p95 ≤ 37 ms et maximum ≤ 70 ms. `--exiger-30` signale un seuil non tenu (code 2), sans supprimer le rapport ; le code 1 indique un fichier non validé. Une prise trop courte ne valide pas la cadence, même si la moyenne paraît bonne. Les mesures ne prouvent pas la synchronisation perceptuelle ou la fluidité de l’aperçu : écouter et regarder la prise entière. Comparer la durée de la prise et du son au témoin de 23,1 s (+ bref maintien final) pour repérer une fin tronquée.

## Résultat à renvoyer

```text
Modèle / Android / build :
ABI (si confirmée) / espace libre / mode avion + Wi-Fi coupé :
HD portrait : fichier + JSON / image et son OK ?
HD paysage : fichier + JSON / image et son OK ?
4K portrait : fichier + JSON ou message exact + capture / HD de secours OK ?
4K paysage : fichier + JSON ou message exact + capture / HD de secours OK ?
Rotation en pause / essai Atlas (facultatifs) :
```

Si ADB est déjà configuré, `adb shell dumpsys package io.github.initdv.lectura.videoqa` (ligne `primaryCpuAbi`) permet de confirmer `arm64-v8a`. Ne pas joindre de numéro de série, de projet personnel ni de journal système complet. Un passage ne vaut que pour le modèle, le build, le ratio et le format observés.

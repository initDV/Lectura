# Décisions de la version PC (Linux natif)

Journal des choix faits pendant la mise à parité PC ↔ Android. Chaque entrée indique le choix et la raison, pour pouvoir le relire.

## D1 — Pas de branche dédiée à la version PC

- **Choix** : tout le travail reste sur la branche de session `arena/d2229c4f-lectura`.
- **Raison** : la session ne travaille que sur une seule branche, et Arena suit cette branche. Créer une branche PC aurait fait sortir le travail de la session. Aucune branche n'a donc été créée ni poussée.

## D2 — Vérification uniquement par la CI `linux.yml`

- **Choix** : la version PC n'est compilée et testée que par la CI (`.github/workflows/linux.yml`, Debian 12).
- **Raison** : l'environnement de travail n'a ni Qt 6, ni librsvg, ni cmake, ni ffmpeg, et `apt` n'est pas accessible. Les statuts « fait » de `PARITE-PC-ANDROID.md` ne viennent donc pas d'une exécution locale. Les statuts « à vérifier » attendent un run CI ou un test sur machine réelle.

## D3 — « À vérifier » n'est pas compté comme « fait »

- **Choix** : une fonction présente dans le code mais jamais exécutée reste « à vérifier ».
- **Raison** : éviter de déclarer la parité sur de simples lectures de code.

## D4 — Moteurs vocaux propres à Android non portés (confirmé par l'utilisateur)

- **Choix** : Kokoro (Sherpa-ONNX), Estelle (Pocket TTS, Mimi) et Piper restent Android seulement. Le PC garde eSpeak NG et Siwis HD.
- **Raison** : chacun ajoute un runtime, un modèle et une licence à vérifier, et augmente la taille du paquet. Le « garde la taille de l'application raisonnable » demandé exclut de les embarquer sans décision explicite.

## D5 — Mises à jour de l'Atlas : à l'ouverture de la fenêtre Atlas, avec accord

- **Choix (validé par l'utilisateur)** : aucune requête réseau au démarrage. La vérification d'une nouvelle version de l'agent de l'Atlas n'a lieu qu'à l'ouverture de la fenêtre Atlas, et seulement après l'accord de l'utilisateur. Rien ne s'installe sans « Installer ». « Plus tard » reporte la proposition.
- **Déroulement** (`7d63942`, `51ef422`) : à l'ouverture de la fenêtre Atlas, une question demande si l'on vérifie maintenant. « Pas maintenant » ne lance aucune connexion. Un accord lance la vérification ; « Installer » télécharge, « Plus tard » retire la proposition.
- **Raison** : le « hors ligne par défaut » interdit toute requête au lancement. L'Atlas doit pourtant détecter une nouvelle version comme sur Android. Les mises à jour de l'application elle-même restent manuelles, en attendant un dépôt `apt`.

## D6 — Pas de télémétrie

- **Choix** : aucune collecte, sur PC. La télémétrie Android reste vide tant qu'aucun serveur n'est défini (`Telemetry.java`), et n'est pas portée.
- **Raison** : garde-fou « sans statistique ».

## D7 — Projets et exports dans `~/Lectura/Projets` (confirmé)

- **Choix (validé par l'utilisateur)** : projets et exports vont dans `~/Lectura/Projets` par défaut, modifiable. La bibliothèque lit ce dossier ; elle n'utilise pas de base privée.
- **Raison** : le modèle Android repose sur MediaStore et des URI, qui n'existent pas sur Linux. Un dossier visible par l'utilisateur remplace ces URI sans rien cacher.

## D8 — Aucune donnée utilisateur modifiée

- **Choix** : aucune modification de projets ou de données existantes. Les tests n'écrivent que dans des dossiers temporaires.
- **Raison** : garde-fou « n'efface ni ne réécrit jamais de données ».

## D9 — Aucune publication PC dans cette passe

- **Choix** : pas de tag ni de release pour la version PC. Le paquet n'est construit que par la CI, en artefact.
- **Raison** : aucune demande de publication pour la version PC. Les publications exigent une demande explicite.

## D10 — Version Android intacte

- **Choix** : aucun fichier sous `android/` n'est modifié pour cette passe.
- **Raison** : demande explicite. Les fichiers Android ne servent qu'à la lecture comme référence.

## D11 — Audio conservé à côté du projet

- **Choix** : dans le dossier des projets, un projet importé avec un fichier audio garde une copie de ce fichier dans un fichier voisin (`<nom>.audio.<extension>`). La duplication copie le `.lectura`, ce fichier voisin et les repères.
- **Raison** : sur Android, la duplication copie l'audio privé du projet (`Project.duplicate`). Le format `.lectura` ne contient ni audio ni chemin absolu : l'audio doit donc vivre à côté. Ce choix ajoute de l'espace disque ; il est signalé dans l'interface.
- **Statut** : codé et testé au lot 2. La copie se fait à l'enregistrement (pas à l'import) ; à l'ouverture, l'audio voisin est repris automatiquement ; le dialogue signale le coût disque.

## D12 — Recherche, tri et nom de copie comme sur le Web et Android

- **Choix** : recherche = sous-chaîne sur le titre replié (NFD sans marques, minuscules). Tri : « Plus récents » (défaut), « Plus anciens », « Titre (A–Z) » avec repli sur la date. Copie : « {titre} (copie) », titre source tronqué à 180 caractères.
- **Raison** : ce sont les règles du Web (`src/ui/projets.js`) et d'Android (`Screens.java`, `Project.duplicate`). Le tri par titre utilise un repli sans accents et sans casse, en remplacement de la collation ICU (non disponible sans Qt/ICU ici). L'écart est mineur pour le français.

## D13 — Logique testable hors Qt

- **Choix** : la bibliothèque (`library_core`) et les sous-titres (`subtitles`) sont écrits en C++ standard. Ils n'utilisent pas Qt, ce qui permet de les compiler et de les tester avec `g++` seul.
- **Raison** : l'environnement de travail n'a pas Qt. Le test `linux-pure` (`ctest`) couvre la recherche, le tri, les noms, la lecture et l'écriture SRT/VTT, et l'aller-retour. Il a été vérifié avec et sans sanitizers, et une régression volontaire est détectée.

## D14 — Sous-titres comme sur Android

- **Choix** : import SRT/VTT identique à `Script.importSubtitles` (BOM, CRLF, blocs séparés par deux sauts de ligne, première ligne de temps seulement, balises HTML retirées, fin au moins 1 ms après le début, tri par début). Export SRT numéroté et VTT avec en-tête, sans les lignes de terminal `$ ` et `# `.
- **Raison** : fichiers échangeables entre Android, PC et Web sans changement de sens.

## D15 — Le projet ouvert ne se renomme pas depuis la bibliothèque

- **Choix** : dans la bibliothèque, le projet ouvert dans la fenêtre ne peut pas être renommé. Un message renvoie au champ Titre.
- **Raison** : la fenêtre garde le titre en mémoire ; un renommage venu de la bibliothèque serait effacé par le prochain enregistrement. Aucune donnée n'est perdue dans ce cas.

## D16 — Import de sous-titres : nouveau projet à l'ouverture, texte remplacé dans le projet ouvert

- **Choix** : ouvrir un `.srt` ou `.vtt` crée un nouveau projet (titre = nom du fichier). Le bouton « Importer des sous-titres » remplace le texte et les temps du projet ouvert, sans toucher au titre ni au personnage.
- **Raison** : même comportement que l'import de texte `.txt` et que `Script.importSubtitles` sur Android.

## D17 — Export des sous-titres après une lecture préparée

- **Choix** : l'export SRT/VTT utilise les temps de la piste préparée. Sans piste (aucune lecture lancée), un message le demande au lieu d'exporter des temps approximatifs.
- **Raison** : les temps dépendent de la voix et de la durée réelle, comme l'export WAV du PC qui exige aussi une piste préparée. Les répliques de commande (« $ ») et de commentaire (« # ») ne sont pas écrites.

## D18 — L'audio importé n'est copié qu'à l'enregistrement

- **Choix** : importer un fichier audio n'écrit rien dans le dossier des projets. La copie voisine est créée au moment d'enregistrer le projet.
- **Raison** : garde-fou « ne jamais modifier de données sans action de l'utilisateur ». Un projet non enregistré ne laisse aucun fichier.

## D19 — MP3 et WebM par FFmpeg, réglages d'Android

- **Choix** : le MP3 est encodé par FFmpeg (`libmp3lame`), sans étiquette ID3 ni en-tête Xing. Le débit suit la règle de `Mp3.java` : 128 kb/s si les deux canaux sont identiques partout (voix mono), 192 kb/s sinon. La piste interne reste stéréo (`Track::channels = 2`). Le WebM utilise VP9 à 1,2 Mb/s et Opus à 96 kb/s en mono ou 160 kb/s en stéréo, comme `MediaExport.java`. Le MP4 garde AAC à 160 kb/s stéréo, inchangé depuis 1.2.1.
- **Raison** : le PC n'a pas de LAME en Java. FFmpeg est déjà une dépendance du paquet (`package.sh`). Le même encodeur LAME ne donne pas forcément les mêmes octets qu'Android. Le débit fixe du WebM remplace le CRF, pour rester dans les réglages Android.
- **Écarts** : le MP4 n'applique pas la règle mono (96 kb/s) d'Android. Il n'est pas changé, car sa sortie est déjà livrée ; à aligner dans un lot ultérieur si la parité l'exige.

## D20 — Recherche dans la lecture : non portée

- **Choix** : la fonction « Recherche dans la lecture » n'est pas portée. Elle est classée « Sans objet » dans `PARITE-PC-ANDROID.md`.
- **Raison** : elle n'existe ni dans le code Android (`android/src/…`, `assets.mjs`), ni dans `docs/ANDROID_INVENTAIRE.md`, ni dans le Web (`src/`). Les seules recherches sont celles des projets (titre) et du catalogue Atlas, déjà portées. Le « Oui » de l'état des lieux initial était une erreur.

## D21 — Présentation plein écran comme sur Android

- **Choix** : le bouton « Présenter » (zone d'aperçu), F5 et Échap entrent et sortent de la présentation. La fenêtre passe en plein écran et ne garde que la scène, la barre de lecture et la notification. En sortant, l'état plein écran d'avant est rétabli.
- **Raison** : Android masque l'éditeur et agrandit la scène en mode présentation (touche P, bouton, retour). Le PC utilise F5 à la place de P, pour ne pas entrer en conflit avec la saisie du texte.

## D22 — Médiathèque : exports mémorisés localement, retrait sans suppression

- **Choix** : les vidéos (MP4, WebM) et les MP3 exportés depuis Lectura sont mémorisés dans les réglages locaux (200 au plus ; les fichiers disparus sont ignorés). La médiathèque les liste, avec le filtre Tous, Vidéo, Audio. « Renommer » renomme le fichier sur le disque, sans jamais écraser (« nom (2) »). « Retirer de la liste » ne supprime jamais le fichier. WAV et PNG ne sont pas listés, car Android ne les range pas dans « Mes vidéos ».
- **Raison** : Android passe par MediaStore, le PC n'a pas d'équivalent. Scanner un dossier obligerait à deviner quels fichiers sont des exports. La règle « supprimer de la médiathèque ne touche pas aux copies » vient d'Android (`mv.confirmer`). Le fichier reste à l'endroit choisi par l'utilisateur (D8).
- **Écart** : pas d'option « Sauvegarder aussi dans l'app » : l'export PC est toujours enregistré là où l'utilisateur le demande.

## D23 — Quatre thèmes du terminal, onze apparences

- **Choix** : Sombre, Matrix, Ambre et Océan, avec les couleurs de `src/modules/themes.js`. Un préfixe « $ » prend la couleur d'invite, la commande la couleur de commande, « # » la couleur de commentaire, la parole la couleur de texte, comme sur Android. Le thème Sombre remplace les couleurs du terminal qui existaient sur PC par celles d'Android : la mise en page par défaut change légèrement.
- **Apparences** : onze identifiants des deux côtés (noir-rouge par défaut, plus dix). Le libellé « dix apparences » de l'état des lieux était faux. Un test vérifie la liste et l'ordre.
- **Raison** : mêmes valeurs que le Web et Android, donc les projets se comprennent d'une plateforme à l'autre.

## D24 — Atlas des dessins : fenêtre à part, packs à la demande

- **Choix** : l'entrée « Atlas des dessins… » du menu ouvre une fenêtre. Elle ne télécharge rien à l'ouverture. « Vérifier les mises à jour » lit l'index publié ; chaque pack absent ou plus récent est proposé avec « Installer » ou « Plus tard ». « Plus tard » retire la proposition pour la session ; elle revient à la prochaine vérification. Rien ne s'installe sans « Installer ».
- **Reprise et vérification** : même logique que `HoloAtlas.java` (index schéma 1 ; une entrée invalide refuse l'index ; 206 ajoute la suite, 200 repart de zéro, 416 vaut complet ; taille puis SHA-256 avant installation ; une seule version gardée par domaine). Le fichier partiel reste en `.zip.part` et ne compte pas comme installé.
- **Écart** : le panneau de répertoire existant (page HOLO, `AtlasPanel`) n'est pas modifié. Il appartient à la branche HOLO. Les dessins, eux, arrivent par cette fenêtre.
- **Raison** : les 400 dessins ne vont pas dans le `.deb` ; sans Atlas installé, tout reste utilisable hors ligne.

## D25 — Mono détecté sur le contenu, pas sur les canaux de la source

- **Choix** : `Track` reste en 48 kHz stéréo. Le mono est détecté quand les deux voies sont identiques partout (`monoContent`) : 128 kb/s mono en MP3, 96 kb/s mono en AAC et Opus, sinon 192 et 160 kb/s stéréo. Qualité LAME 3, sans ID3 ni en-tête Xing, comme `Mp3.java`.
- **Écart** : Android se base sur le nombre de canaux de la source. Une source stéréo dont les deux voies sont identiques sort en mono sur PC (et en stéréo sur Android). Les voix de Lectura étant mono à l'origine, le cas courant est identique.
- **Raison** : l'import passe par `-ac 2` (`model.cpp`), donc le nombre de canaux d'origine n'est plus disponible à l'export sans changer le format de piste.
- **Test** : `audioAndWebm` (MP3 mono 128 kb/s, stéréo 192 kb/s) et `videoExports` (AAC mono, une voie).

## D26 — Cadrage : taille, zoom et décalages dans le projet ; largeur, hauteur et texte non portés

- **Choix** : la page Caméra règle la taille (1–5000 %), le zoom (5–1000 %), le décalage horizontal et le décalage vertical (±100 %). Les bornes et les valeurs par défaut sont celles du mode Classic d'Android (`SceneLayout.Control`). Les réglages sont enregistrés dans `camera` du projet, à côté de `taille` déjà présent. « Cadrage par défaut » remet les quatre valeurs à leur défaut. Sans réglage, le personnage reste centré comme avant.
- **Écart** : Android garde le cadrage par mode dans les réglages de l'appareil (`cadrageScene`) ; le PC le garde dans le projet, qui le transporte avec lui. Largeur et hauteur de la colonne, et position du texte, n'ont pas d'équivalent sur la scène PC : le terminal est un panneau à part, pas une zone de la scène. Ces trois réglages ne sont pas portés.
- **Raison** : le format `.lectura` partagé n'est pas modifié (Android et le Web ignorent `camera`). Le cadrage par mode des hologrammes est hors périmètre.
- **Test** : `framing` (zoom, bornes, décalages extrêmes, défauts inchangés).

## D27 — Échange `.lectura` : format v1 inchangé, limites connues

- **Choix** : le format v1 n'est pas modifié. Le PC lit les champs du Web et d'Android, et conserve à l'enregistrement les champs qu'il ne connaît pas (`decor`, `camera`, `reglages.decisionsHolo`, `reglages.fond`, `reglages.contexteHolo`). Trois exemples (`tests/fixtures/lectura/`, un par plateforme) sont lus par le PC (`lecturaExchange`) et par le Web (`tests/lectura-echange.test.js`). Ce sont des exemples écrits à la main d'après les sérialiseurs de chaque plateforme, pas des sorties d'appareils.
- **Limite 1** : le Web et Android n'enregistrent que leurs propres champs. Un projet ouvert puis enregistré sur Android ou le Web perd `decor` et `camera` du PC : le cadrage et les couleurs du décor reviennent aux valeurs par défaut. Android et le Web ne sont pas modifiés (demande de la passe).
- **Limite 2** : `reglages.fond` (fond uni d'Android et du Web) est conservé par le PC, mais le PC ne le dessine pas. Ligne « Fond uni » en « Manquant ».
- **Raison** : changer le format ou les deux autres plateformes dépasse le périmètre du PC. Le fichier reste lisible dans les deux sens.
- **Test** : `lecturaExchange` (ctest) et `tests/lectura-echange.test.js` (Vitest). Un fichier réel, produit par un téléphone ou le Web, reste à ouvrir sur PC à la main.

## D28 — Phrases de contexte des émotions : robots oui, lectrices non

- **Constat** : sur Android 1.1.6, `Mood.java` ajoute aux émotions de `direction.json` les phrases de `contexts` (poids 1,55). Elles sont ignorées pour les lectrices (Aïcha). Le PC n'en avait pas : `compilerLexique` ne lit que `emotions`.
- **Choix** : le PC ajoute ces phrases au lexique des robots dans `linux/motion/runtime.js` (lexique propre au PC, premier contexte gagnant comme `putIfAbsent`, geste conservé). Aïcha reçoit le lexique de base, comme sur Android.
- **Pourquoi pas le Web** : le Web (`src/modules/sentiment.js`, `humeur.js`) n'est pas modifié, pour ne pas changer son comportement sans demande.
- **Test** : `tests/linux-contextes.test.js` (Vitest). Le test `linux.yml` n'exécute pas Vitest : le test est donc lancé par `npm test`.

## D29 — Brouillon automatique hors du dossier des projets

- **Choix** : comme `draft.json` sur Android, l'état du projet ouvert est gardé à part dans `brouillon.json`, dans les données de l'application (pas dans `~/Lectura/Projets`). Il est écrit toutes les 5 secondes si son contenu a changé, supprimé si le texte est vide, et repris au lancement. Il garde le chemin du projet enregistré, l'audio importé pas encore copié (D18) et l'état « modifié ».
- **Repris comme modifié** : le lancement suivant ouvre le projet avec « * » dans le titre, pour que la fermeture demande toujours d'enregistrer ce qui ne l'est pas.
- **Abandon** : « Ne pas enregistrer » à la fermeture supprime le brouillon des modifications abandonnées. Un enregistrement le garde à jour.
- **Test** : `draftRestore` (`checks.cpp`), avec `LECTURA_TEST_DRAFT` pour isoler le fichier.

## D30 — Journal d'erreurs et « À propos » comme Android, en mémoire

- **Choix** : le journal garde les 50 dernières erreurs affichées depuis le lancement (`Window::notify`), en mémoire seulement, comme `journal` d'Android. Il n'est pas écrit sur le disque, rien n'est envoyé, aucune statistique. Le bouton « Copier le rapport d'erreur » met la version, la distribution et le journal dans le presse-papiers ; « Vider le journal » ne touche à aucun fichier.
- **À propos** : la fenêtre remplace la boîte `QMessageBox` d'origine. Elle reprend description, confidentialité (sans mention de données d'usage : le PC n'en collecte pas), licences des composants que le PC utilise, et le journal.
- **Écart** : Android journalise aussi les exceptions non affichées ; le PC ne journalise que les erreurs affichées. La liste des raccourcis et « Revoir le tutoriel » attendent le didacticiel.
- **Licences** : le texte PC reprend `THIRD_PARTY_LICENSES.md` pour la voix Siwis, eSpeak NG, ONNX Runtime et LAME, plus Qt et FFmpeg. À relire avant toute release.
- **Test** : `journal` (`linux-pure`, sans Qt) et `aboutAndJournal` (offscreen, capture `apropos.png`, copie et vidage, erreur de `openPath` dans le journal).

## D31 — Didacticiel : trois étapes, non bloquant, sans « Ouvrir l'exemple »

- **Choix** : les trois étapes d'Android (`tuto.1` à `tuto.3`) sont reprises, avec les noms de l'interface PC (« ▶ Lire », « Présenter », « Gérer la voix Siwis HD… »). Il s'ouvre une fois, à la première ouverture de la fenêtre ; « Passer », « Commencer » ou la fermeture marquent le didacticiel comme vu (`tutoriel/vu` dans les réglages). « Revoir le tutoriel » dans « À propos » le rouvre.
- **Écart** : Android, à la fin, charge l'exemple et remplace le texte affiché. Le PC ne le fait pas : l'exemple est déjà là au premier lancement, et remplacer le texte en cours sans demander serait une perte. Le bouton devient « Commencer ».
- **Non bloquant** : le didacticiel est une fenêtre modale à la fenêtre principale, pas une boîte modale de l'application. Les tests n'ont donc pas à le fermer.
- **Test** : `tutorialSteps` (étapes, « Suivant », « Commencer », ouverture et fermeture à la première ouverture ; capture `tutoriel.png`).

## D32 — Fond de la scène et fond uni : dans le projet

- **Choix** : la couleur de fond (`reglages.fond`, `#0d0d12` par défaut comme Android) et le réglage « Fond uni, sans décor » (`reglages.fondUni`) sont enregistrés dans le projet. La scène dessine la couleur de fond, puis le décor sauf en mode uni (`Stage.drawScreen` d'Android).
- **Écart 1** : Android enregistre « Fond uni » comme réglage de l'application. Le PC le met dans le projet, pour que l'aperçu, la capture et la vidéo d'un projet restent identiques d'un lancement à l'autre.
- **Écart 2** : Android ne dessine le décor que dans une zone (`backdropWidth`), et la couleur de fond apparaît autour. Le décor PC couvre toute la scène : hors fond uni, la couleur de fond ne se voit pas. Corriger cela demande de reprendre la géométrie de la zone de décor ; je ne l'ai pas fait ici (ligne « Partiel »).
- **Écart 3** : le mode Atlas de la scène n'existe pas sur PC (l'Atlas y est une fenêtre à part, D24), donc la couleur de l'Atlas n'entre pas en jeu.
- **Test** : `solidBackground` (couleur dans les coins en mode uni, décor présent sans mode uni, personnage visible).

## D33 — Débit AAC de l’export MP4 : réglage comme Android, mesure par les paquets

- **Choix** : `video.cpp` fixe `-b:a 96k` (mono) et `160k` (stéréo), comme `MediaExport.java`.
- **Mesure** : `ffprobe` ne donne pas `bit_rate` pour l’AAC d’un MP4 (échec CI `49787007709`). Le test additionne les paquets audio et divise par la durée.
- **Résultat** : sur le ton de test (signal simple), le débit mesuré est de 72 kb/s, sous la cible. Le test borne donc entre 58 et 106 kb/s : il prouve que le réglage agit, sans prétendre atteindre 96 kb/s sur tous les signaux.
- **Limite** : débit sur une voix réelle non mesuré ; à vérifier à la main (ligne « Partiel », PARITE).

## D34 — Vitest des contextes d’émotions et de l’échange `.lectura` branché dans `linux.yml`

- **Choix** : `linux.yml` lance `npx vitest run tests/linux-contextes.test.js tests/lectura-echange.test.js` après la recette `ctest`, avec le Node 22 déjà installé dans le job.
- **Raison** : sans cela, ces preuves restaient locales ; elles ne comptaient pas dans la CI (D2, D3). Coût : un `npm ci` à la racine.
- **Preuve** : run `49809680497` vert sur `f0737bc`.
- **Limite** : les autres tests Vitest (dont `build-catalogue`, rouge hors périmètre PC) ne sont pas branchés.

## D35 — Téléchargement de l’Atlas testé contre un serveur local

- **Choix** : le téléchargement réel (index, ZIP, reprise, vérification) est testé par un serveur HTTP local dans la recette (`atlasDownload`). L’adresse de l’index et le préfixe des ZIP se changent seulement avec `LECTURA_TEST_ATLAS_INDEX` et `LECTURA_TEST_ATLAS_PREFIX`, comme `LECTURA_TEST_DRAFT`.
- **Sécurité** : sans ces variables, les adresses sont GitHub, et les ZIP restent contraints au préfixe GitHub ; un index hors de ce préfixe est refusé.
- **Ce qui est prouvé** : coupure à 20 000 octets, reprise `Range: bytes=20000-` en 206, installation seulement après vérification de taille et d’empreinte, remplacement si le serveur ignore la reprise (200), refus et suppression si l’empreinte est fausse.
- **Limite** : le téléchargement réel depuis GitHub n’est pas testé en CI (pas de réseau vers `github.com` depuis la recette) ; à vérifier à la main avec le pack publié.

## D36 — Sortie audio : « Suivre le système » par défaut

- **Choix** : la sortie n’est plus fixée au lancement. Par défaut, Lectura suit la sortie par défaut du système. Si la sortie change pendant la lecture, la lecture continue sans revenir en arrière (`Transport::setOutput`, `Transport::refreshOutput`).
- **Réglage** : « Sortie audio » dans Réglages / Voix et son. Le choix est gardé ; s’il est absent (écouteurs débranchés), la sortie par défaut prend le relais sans effacer le choix.
- **Preuve** : `audioControls` (changement vers une sortie absente : la lecture continue, la position ne recule pas, retour à « Suivre le système ») et `interfaceText` (liste présente). Le Bluetooth réel n’est pas testable en CI : à vérifier à la main.

## D37 — Voix Siwis HD : téléchargement dans Lectura

- **Choix** : le modèle se télécharge dans l’application (`ModelDownload`) : progression, reprise par `Range`, vérification de taille puis de SHA-256 avant rangement, activation automatique. Plus d’ouverture du navigateur. Un seul bouton (« Télécharger » / « Supprimer »). L’import manuel reste, sous « Avancé ».
- **Preuve** : `voiceDownload` (coupure à 20 000 octets, reprise 206, empreinte fausse refusée et supprimée). Le téléchargement depuis l’adresse publique du modèle n’est pas testé en CI : à vérifier à la main. Licence du modèle : CC BY 4.0 (`linux/voice/Siwis-LICENCE.md`, à garder dans le paquet).

## D38 — Toutes les voix et tous les moteurs d’Android existent sur PC

- **Décision** : demande de l’utilisateur (correction du 2e message) : toutes les voix et tous les moteurs d’Android doivent exister sur PC. D4 (« eSpeak NG et Siwis HD seuls ») est **annulée**. Kokoro (Siwis, voix 30), Estelle (Pocket TTS) et Mimi, Piper (Gilles) sont donc à porter.
- **Mode de livraison** : chaque voix se télécharge à la demande dans l’application, comme Siwis HD (D37) : progression, reprise par `Range`, vérification SHA-256 avant rangement, sans navigateur. Même liste et mêmes noms qu’Android.
- **Licences à respecter** :
  - Estelle (Pocket TTS, Kyutai) : poids CC BY 4.0. Attribution à l’auteur de la voix dans « À propos » et `THIRD_PARTY_LICENSES.md`. Clause d’usage : pas de clonage ni d’usage trompeur sans accord (à relire sur la fiche officielle avant publication).
  - Kokoro-82M (hexgrad) : poids Apache-2.0. La phonétisation passe par eSpeak NG (GPLv3, déjà embarqué). Attribution dans `THIRD_PARTY_LICENSES.md`.
  - Piper (Gilles) : **retiré du PC** (demande 9, voir D43) ; licence à vérifier avant toute réintégration.
- **Test** : serveur HTTP local (`LECTURA_TEST_*`), comme `voiceDownload` et `atlasDownload`, branché en CI. Le téléchargement réel depuis les dépôts publics reste à vérifier à la main.
- **Statut** : « Manquant » dans `PARITE-PC-ANDROID.md` tant que le moteur et les tests ne sont pas en CI.
- **État** (CI `738f339` verte) : voix Piper Lectura HD portées (catalogue, configuration, téléchargement avec reprise et SHA-256, locuteurs MLS, sélecteur dans Voix et son). Tests `hdVoiceCatalogue` et `hdVoiceDownload` (serveur local). Estelle et Kokoro restent à porter. Licences par voix dans `THIRD_PARTY_LICENSES.md` (section « Voix Lectura HD ») et dans « À propos ». Tom (AGPLv3) et UPMC (CC BY-SA 4.0) restent sur PC avec auteurs, licences et note AGPLv3 : décision de l’utilisateur (demande 8). Gilles : **retiré du PC** (D43) ; fiche CC0, mais base Ryan CC BY-NC-SA 4.0 : **conflit ouvert**. L’index publié (`models/index.json`, avec `sha256`) n’est pas encore régénéré ni publié : cela demande un push sur `main` (`deploy.yml`), à faire à part.

## D39 — Terminal : police, taille et titre comme Android

- **Police** : JetBrains Mono est fournie dans `linux/desktop/jetbrains-mono.ttf`, même fichier que `fonts/jetbrains-mono-latin.woff2`, converti en TTF comme `android/build.sh` (fontTools). Elle est chargée une fois par `Window`. Si elle manque, le terminal prend la police à chasse fixe du système. Le choix « Système » donne toujours cette police. Licence : SIL OFL 1.1 (`fonts/OFL-JetBrainsMono.txt`, installée dans `doc/lectura`).
- **Taille** : 12 à 40 px, par projet (comme Android, `fontSize`).
- **Titre** : global, dans les réglages (`QSettings` `terminal/titre`, 60 caractères max), affiché dans la barre du terminal. Comme Android (`titreTerminal`), il n’est pas une donnée du projet.
- **Aperçu** : page Texte, mêmes couleurs, police et taille que le terminal.
- **Preuve** : `terminalThemes` (taille 30 px appliquée, police Système, titre affiché et enregistré, bornes 12 à 40). Le rendu réel sur machine : à vérifier.
- **Piège trouvé en CI** : `QLatin1String("Système")` lit l’UTF-8 en Latin-1, donc la comparaison échouait (`49921047442`). Corrigé en `QStringLiteral`.

## D40 — Formats vidéo 16:9, 1:1 et 9:16 ; défaut 9:16 comme Android

- **Choix** : trois formats comme Android : 16:9 (1280 × 720), 1:1 (720 × 720), 9:16 (720 × 1280). Le défaut est 9:16, comme `formatVideo` sur Android (`ExportUi`). Le PC avait 16:9 par défaut ; ce changement suit la logique Android, demandée pour la parité.
- **Disposition carrée** : personnage à gauche, terminal à droite, même hauteur que le paysage (`SceneLayout.SQUARE` sur Android). Pas de réglage de cadrage propre à ce format.
- **Réglage** : `export/format` (16:9, 1:1 ou 9:16). L’ancien `export/portrait` est encore lu s’il n’y a pas encore de `export/format`.
- **Preuve** : `videoExports` (carré 720 × 720 avec ffprobe, conversion de format). `linux/tests/installed.sh` attend désormais 720 × 1280 après un export depuis le `.deb` installé (défaut 9:16).
- **À vérifier** : rendu du carré à l’écran (texte à 23 px dans 300 px de large) sur un vrai export.

## D41 — « Rechercher une mise à jour » : jamais au démarrage, téléchargement vérifié

- **Décision** : demande de l’utilisateur (demande 8). « Ouvrir la page des versions » est remplacé par « Rechercher une mise à jour », dans « À propos » et dans Réglages. Aucun appel réseau au démarrage ni à l’ouverture de la fenêtre ; seul le clic sur « Rechercher » interroge GitHub.
- **Source** : publications `linux-vX.Y.Z-R` de `initDV/Lectura` (API GitHub), brouillons exclus. `releases/latest` n’est pas utilisé : il pointe vers l’Android (`v1.2.3`).
- **Parcours** : « Rechercher » → « Installer » ou « Plus tard ». Le téléchargement du `.deb` reprend avec `Range` (fichier `.part`), puis vérifie la taille et le SHA-256 publié dans le `.sha256` du même tag. Rien n’est installé sans empreinte correcte. L’installation passe par `pkexec apt-get install -y <paquet>`. Ensuite, « Relancer Lectura ».
- **Test** : `releaseParsing` (tags, brouillons, `.deb` et `.sha256` requis, comparaison des révisions, empreinte) et `updateDownload` (serveur local, `LECTURA_TEST_UPDATE_API`, `LECTURA_TEST_PKEXEC` pointant vers un faux `pkexec`, empreinte fausse refusée). CI seulement.
- **À vérifier à la main** : fenêtre d’authentification réelle de `pkexec` sur un bureau, relance après installation, et une vraie mise à jour entre deux pré-versions.

## D42 — Pré-versions du `.deb` : révision incrémentée, SHA-256 affiché

- **Choix** : le paquet vaut `X.Y.Z-R`. `R` vient de `linux/PACKAGE_REVISION` (1.2.1-2, 1.2.1-3…). Il est incrémenté à chaque test publié. `--version` et « À propos » affichent la même valeur (`packageVersion()`).
- **Publication** : job `publish` de `linux.yml`, lancé à la main avec `gh workflow run linux.yml --ref arena/d2229c4f-lectura -f publier=linux-vX.Y.Z-R`. Il ne tourne qu’après les jobs `build` et `install` verts, sur le commit testé. Il vérifie que le `.deb` correspond au tag, puis crée le tag et une **pré-version** GitHub (jamais « Latest ») avec le `.deb` et son `.sha256`. Le tag est créé par la CI : aucun `git push --tags` à la main.
- **Limites** : rien n’est publié tant que la CI n’est pas verte. Le téléchargement réel depuis GitHub reste à vérifier à la main.
- **Premier essai** : `linux-v1.2.1-2` publiée le 2026-12-17 à partir du run CI `50031618679` (commit `f4c6d0a`, tous les jobs verts). SHA-256 du `.deb` : `4abf9c0e…9af7792`, dans le corps de la pré-version et dans le `.sha256`.
- **Écart** : « À propos » n’affiche pas le SHA-256 du paquet. Le `.deb` ne peut pas contenir sa propre empreinte ; elle reste sur la page de la pré-version. Affichage possible plus tard, par exemple depuis un fichier d’empreinte installé à part.
- **Limite** : les jobs `install` vérifient le `.deb` sur trois distributions ; l’artefact n’a pas pu être téléchargé depuis le bac à sable (hôte de stockage hors liste autorisée).

## D43 — Gilles retiré du PC et de l’index

- **Décision** : demande 9. La voix Gilles est retirée du catalogue PC, de `tools/fetch_voice.mjs` et des licences publiées, tant que sa licence n’est pas vérifiée.
- **Motif** : la fiche Gilles annonce CC0, mais le modèle est affiné depuis Ryan (low), dont la fiche indique CC BY-NC-SA 4.0. Le conflit n’est pas tranché.
- **Android** : non modifié (la demande ne le prévoit pas ; Android garde Gilles, à trancher séparément).
- **Index** : `models/index.json` n’est pas versionné. Il est généré par `tools/fetch_voice.mjs` dans la CI de déploiement (`deploy.yml`, `npm run voice`), avec les sha256 calculés là-bas. Le retrait prend donc effet au premier déploiement de `main` qui contient ce commit ; la clé de cache `models/` dépend de l’outil, donc le cache est renouvelé. Un commit direct sur `main` n’a pas été fait : la branche de travail ne pousse que sur elle-même. Un commit séparé sur `main`, limité à l’outil, reste à faire après fusion ou sur demande.
- **Test** : `hdVoiceCatalogue` (CI) vérifie 9 voix et l’absence de Gilles.
- **Reste à vérifier** : qu’aucune copie de Gilles ne reste dans un paquet installé.

## D44 — Vitesse de la voix : 1,15 par défaut sur PC

- **Décision** : demande 9. Défaut 1,15 ; curseur de 0,50 à 2,00 (pas de 0,05) dans Projet, enregistré dans `audio.voix.vitesse`.
- **Écart avec Android** : Android part de 1,00 (`Project.java`, défaut) ; le PC part de 1,15. À trancher si la parité doit être exacte.
- **Effet** : la synthèse Piper utilise `length_scale = 1 / vitesse` (`siwis.cpp`). Un projet ancien garde sa vitesse ; sans valeur enregistrée, 1,15.
- **Test** : à vérifier à la main (écoute du rythme à 1,15 et 2,00).

## D45 — Polices libres, taille et lisibilité

- **Polices** : JetBrains Mono, Inter, Lora, Nunito, Atkinson Hyperlegible, et « Système ». Toutes sont sous licence OFL 1.1 ; les TTF viennent des paquets npm `@expo-google-fonts/*` (inter 0.4.3, lora 0.4.2, nunito 0.4.2, atkinson-hyperlegible 0.4.1) et sont dans `linux/desktop/fonts/` avec leurs textes de licence `OFL-*.txt`.
- **Chargement** : `registerFonts()` enregistre les TTF au démarrage (avant le thème).
- **Interface** : police et taille (10 à 22 px, 13 par défaut) dans « Appli ». Le thème met ses tailles à l’échelle ; `font-size` fixe du terminal retiré du QSS.
- **Terminal** : police et taille par projet, comme Android (D39) ; les deux réglages sont séparés de l’interface.
- **Lisibilité** : interlettrage 0 à 2 px, espace entre les mots 0 à 8 px, interligne 100 à 200 %, marges 60 à 160 %. Préréglages : Confort (0,6 / 4 / 150 / 140), Standard (0,3 / 2 / 130 / 100), Compact (0 / 0 / 115 / 70). Aperçu en direct.
- **Limite** : ces valeurs sont des points de départ, non validés par des lecteurs ; le rendu réel reste à vérifier à la main.

## D46 — Projet regroupe le rendu

- **Décision** : demande 9. Dans Projet : format vidéo en un clic (16:9 YouTube, 1:1, 9:16 TikTok ; même réglage `export/format` que l’export), vitesse de la voix, volume (même valeur que la barre de lecture).
- **Taille** : Lectura n’a pas de réglage de taille de vidéo séparé ; le format fixe la résolution (1280 × 720, 720 × 720, 720 × 1280). Interprétation de « taille et format » : c’est le format qui règle la taille.
- **Zone de texte** : réduite à 92 px (environ quatre lignes) ; « Agrandir la zone de texte » la porte à 340 px.
- **Page** : Projet défile désormais, pour que les réglages tiennent sur petit écran.

## D47 — Sortie audio « Suivre le système »

- **Problème signalé** : sur le `.deb` 1.2.1-2, « Suivre le système » restait sur « Interne stéréo » et n’atteignait pas les écouteurs Bluetooth (Air-5, AirPods).
- **Hypothèse non confirmée** : `Transport` demande d’abord le format 48 kHz stéréo 16 bits (format de la piste), puis un format accepté par le périphérique (fréquence préférée, 44,1 / 32 / 16 / 8 kHz, mono ou stéréo, 16 bits ou flottant), et convertit le PCM de la piste.
- **Diagnostic** : « Voix et son » affiche la sortie réellement utilisée (« Lecture sur : … »), le libellé « Suivre le système » indique le périphérique par défaut courant, et « Actualiser les sorties » relit la liste.
- **Limite** : aucun test Bluetooth n’est possible dans le bac à sable. À vérifier à la main avec l’Air-5 et les AirPods, en profil A2DP puis HFP.

## D48 — Bloc 2 : design PC repris d’Android (pré-version 1.2.1-4)

- **Jetons** : `tools/gen-pc-themes.py` génère `linux/src/themes.inc` depuis `src/ui/styles/themes.css`, la même source qu’Android. 22 jetons, dont `violet` et `violet-fill` (couleur du bouton primaire Android). Les 19 premiers jetons ne changent pas.
- **Boutons** : secondaires sur `surface-2` avec contour ; primaire rouge plein en `violet-fill`, rayon 12 px, texte blanc gras (comme `Ui.button` sur Android). Survol, pressé, actif, focus et désactivé sont distincts.
- **Rail** : état actif avec un trait d’accent à gauche ; focus en couleur de focus.
- **Champs, cases, barres** : contours de 1 px, survol plus marqué, focus en couleur de focus ; cases et barres de défilement arrondies.
- **Cartes et ombres** : cartes en `radius-lg` (18 px) ; « À propos » présente ses sections comme des cartes avec ombre portée (`QGraphicsDropShadowEffect`). **Limite** : une fenêtre de premier niveau ne peut pas porter d’ombre hors de ses bords sous Qt ; les autres dialogues gardent contour et fond `surface`.
- **Icônes** : les icônes du rail existaient déjà (chemins dessinés) ; elles sont conservées.
- **Largeur** : minimum 900 px (824 px auparavant). `noClippedText` teste 900, 1280, 1920 et 2560 px.
- **Captures** : si `LECTURA_CAPTURE_DIR` est défini, le test écrit une capture de la page Projet à chaque largeur ; le workflow les publie dans l’artefact `Captures-Linux-responsive`.
- **Limites** : aucune comparaison visuelle avec Android n’a été faite : les captures Android ne sont pas dans le dépôt et l’artefact n’est pas téléchargeable depuis le bac à sable. À comparer à la main, à partir de l’artefact et des captures Android fournies.

## D49 — Bloc 3 : état, éléments bloquants et ordre de travail

- **Hologrammes, ce qui existe**
  - Android : planificateur `HoloPreplanner.java` (718 lignes), `HoloPlan.java`, `HoloTriggers.java`, `HoloMoodGate.java` ; catalogue `HoloCatalog.java` ; Atlas `HoloAtlas.java`, `HoloAtlasPanel.java`, `AtlasPlan.java`, `AtlasPacks.java` ; rendu `HoloView.java`, `HoloMotion.java`, `FrameCadence.java`. Tests hôte : `android/tests/host/HoloPreplannerCheck.java`, `HoloPlanCheck.java`, `HoloTriggersCheck.java`.
  - Référence de données : `tools/preplanificateur/ref.py`, `export_attendu.py`, et les jeux `tests/fixtures/preplanificateur`.
  - Web : `src/modules/atlas/` (calage, catalogue, projection, gestes, planches, répertoire, condensation, scénarios…) et `src/ui/atlas-hors-ligne.js`.
  - Dessins : `android/atlas-hologrammes/dessins/*.svg` (une quarantaine de fichiers).
  - Autres branches : aucune. Les preuves `docs/preuves-holo/` sont non suivies et ne sont pas versionnées.
- **Hologrammes, ce qui existe sur PC** : répertoire Atlas (`atlas.cpp`, « Télécharger le répertoire »), packs avec « Installer » et « Plus tard » (`atlas_dialog.cpp`), page HOLO (`window.cpp`, `AtlasPanel`). **Absents** : planificateur, Oui / Non, Automatique, Diagnostic, rendu sur la scène et fond.
- **Ordre proposé** : (1) planificateur, porté de `HoloPreplanner` et `HoloTriggers` vers C++, vérifié contre `tests/fixtures/preplanificateur` en test CI ; (2) réglages Oui / Non / Automatique et Diagnostic ; (3) affichage sur la scène.
- **Voix Estelle et Kokoro, ce qui existe**
  - Estelle : `Pocket.java` (boucle d’inférence avec états, 125 lignes), `Mimi.java`, `LocalUnigram.java` (tokeniseur), `EstelleVariant.java`, `EstelleGain.java`, `VoicePacks.java` (archive ZIP, SHA-256, taille). Le paquet est `fr-pocket-tts-202610-preset.zip` (193 598 080 octets).
  - Kokoro : `Kokoro.java` (79 lignes, via l’API Kotlin/JNI de sherpa-onnx), `G2p.java` (205 lignes, phonétisation), archive `kokoro-int8-multi-lang-v1_0.tar.bz2` (132 353 410 octets).
  - Sur PC, la voix Piper HD fonctionne déjà via ONNX Runtime (`siwis.cpp`). Estelle demande une boucle d’inférence avec états, Kokoro une bibliothèque native sherpa-onnx ou un portage de la phonétisation.
- **Ce qui bloque** : (a) aucune des deux voix n’est encore portée sur PC : une voix téléchargeable sans moteur serait trompeuse, donc rien n’est proposé au téléchargement ; (b) l’extraction ZIP et tar.bz2 demande un outil sur le poste (`unzip`, `tar`), à ajouter aux dépendances du `.deb` ; (c) le test d’audio réel suppose le téléchargement des 190 Mo depuis GitHub dans la CI, et l’écoute reste manuelle.
- **Ordre proposé pour les voix** : Kokoro d’abord (une seule passe ONNX, moins d’états), puis Estelle (boucle Pocket).
- **Blocages externes** : (a) la sortie Bluetooth attend le collage de `pactl list short sinks`, `pactl list sink-inputs short` et `wpctl status` ; ce message ne les contenait pas (placeholder « [à coller] ») ; (b) les captures Android ne sont pas dans le dépôt.

## D50 — Planificateur des hologrammes porté en C++ (bloc 3, étape 1)

- **Port** : `linux/src/holo_plan.{hpp,cpp}` reprend `HoloPreplanner` et `HoloTriggers` d’Android, ligne à ligne : mêmes constantes (2,5 s, 3 s, 14 caractères par seconde, plancher 0,8, seuil 0,55 × ln(N+1)), mêmes listes de mots (banals, négations, passé, pronoms, mots vides), même lemmatisation, même programmation pondérée sans chevauchement, même répétition progressive (score / k), mêmes décisions manuelles (bloquer, forcer, conflit) et même relecture JSON.
- **Détecteur émotionnel** : le planificateur Android dépend du contexte `Mood`, absent sur PC. Le PC utilise le lexique `data/sentiments_fr.json` avec la règle « deux » et les termes forts, comme `LexiconGate` dans `HoloPreplannerCheck.java`.
- **Test CI** : `linux/tests/holo_checks.cpp` (exécutable `lectura-holo-tests`, test `holo-planner` dans `ctest`) lit le catalogue de 400 hologrammes, le corpus, `attendu.json`, le lexique et les passages `tests/fixtures/preplanificateur/six-passages.txt` (texte extrait du test Java). Il reprend les assertions de `HoloPreplannerCheck.java`.
- **Référence Python** : une étape de CI régénère `attendu.json` avec `tools/preplanificateur/export_attendu.py` (qui appelle `ref.py`) et échoue si le fichier change. `python3` est ajouté aux dépendances de la CI Linux.
- **Non porté à ce stade** : `HoloPlanCheck` (mesure de temps, indicative sur téléphone) et le délai entre hologrammes à l’affichage en direct (`HoloTriggers.pick`, `DEFAULT_COOLDOWN_MS`). Le délai relève de l’affichage sur la scène, étape 3.
- **Statut** : écrit sans compilation locale (pas de Qt sur le poste de travail). La validation est la CI.

## D51 — Hologrammes sur PC : Oui / Non, contexte, diagnostic (bloc 3, étape 2)

- **Oui / Non** : réglage de l’application (`modeAtlas` dans QSettings), comme `db.set("modeAtlas")` sur Android. Il n’est pas dans le projet. Non : le planificateur ne tourne pas et le diagnostic est indisponible. Oui : le plan est calculé sur le texte affiché. Le rendu des hologrammes sur la scène relève de l’étape 3 : sur Android, l’atlasMode change aussi la mise en scène, ce que le PC ne fait pas encore.
- **Automatique / Technique / Récit** : `reglages.contexteHolo` du projet, valeurs `auto`, `technique`, `recit`, comme Android. Une valeur inconnue revient à `auto`.
- **Diagnostic** : une fenêtre par passage (type, émotions, candidats), avec les statuts du planificateur en français. Actions : Désactiver (bloquer une fenêtre retenue), Réactiver ou Retirer (retour au mode automatique), Forcer (poser un candidat faible ou écarté). Les décisions sont dans `reglages.decisionsHolo`, une par texte de fenêtre, la dernière gagne, comme Android.
- **Catalogue** : les déclencheurs sont lus dans les ZIP installés de l’Atlas (`holograms/<id>.json` et `<id>.svg`, identifiant valide, identifiant du fichier égal à celui du JSON). Lecture ZIP minimale (`zipread.cpp`, méthodes 0 et 8, zlib). Un hologramme n’est retenu qu’une fois.
- **Lexique** : `data/sentiments_fr.json` est copié dans les ressources par CMake (`assets/data/`). S’il manque, le détecteur émotionnel ne retient rien.
- **Tests** : `holo_checks.cpp` vérifie le ZIP (stocké, deflate, taille maximale, fichier invalide), le catalogue (entrées invalides ignorées) et le lexique chargé.
- **Non vérifié ici** : compilation et affichage (pas de Qt ni d’écran sur le poste). La validation est la CI, puis une vérification à la main de la page HOLO.

## D52 — Hologrammes sur la scène PC (bloc 3, étape 2 suite)

- **Mise en page** : en mode Oui, la scène se partage : personnage à gauche (45 %), hologramme à droite (55 %). Android règle la voie du personnage et la zone par son layout (côté, composition) ; le PC garde un partage fixe, sans réglage de côté pour l’instant.
- **Cadre** : 100 %, centré, dans la zone (96 % de la zone, 2 px de marge). Pas encore de réglage de taille ni de décalage sur PC (Android en a) ; à porter ensuite.
- **Calendrier** : chaque hologramme est planifié sur les répliques de la piste (même règle qu’Android : début dans la réplique parlée, fin au plus tard au début de la suivante, 2,5 s minimum). Le délai de réapparition d’un même hologramme est réglé dans la page HOLO (0 à 600 s, 20 s par défaut, réglage de l’application comme `holoDelai` sur Android).
- **Animations** : le SVG est lu une fois ; à chaque image, les animations CSS (opacité, tirets, translation) sont calculées à l’instant depuis le début de la fenêtre, puis appliquées en style inline (opacité, tirets) et en `<g transform>` (translation). Ainsi la transform propre au dessin est conservée. « Réduire les animations » affiche le dessin figé.
- **Installation** : bouton « Installer des packs Atlas… » dans la page HOLO (même fenêtre que le menu « Atlas des dessins… », même accord avant toute connexion). Le catalogue est relu à la fermeture.
- **Hors périmètre de cette étape** : l’export vidéo n’affiche pas encore les hologrammes (Android les exporte). Cadre réglable, côté du personnage et animation de sortie : à faire.
- **Vérification** : `holo_checks` (fenêtres, délai, cadre, animations, lecture SVG du pack) en CI. L’affichage réel reste à vérifier à la main après installation d’un pack.

## D53 — Téléchargement des packs Atlas : redirections GitHub (révision 12)

- **Constat** : les ZIP publiés dans `initDV/atlas` (GitHub Releases) répondent 302 vers le stockage `objects.githubusercontent.com`. Le téléchargement refusait la réponse 302 annoncée en premier (« Téléchargement refusé par le serveur »).
- **Choix** : une redirection n’est pas une réponse finale. La décision (200, 206 avec plage contiguë, 416) n’est prise qu’à la réponse finale ; une réponse 3xx est ignorée. Les données reçues avant la décision ne sont plus perdues.
- **Test** : `atlasDownload`, cas 4 : le serveur local répond 302 vers un autre chemin ; le pack doit être installé et son empreinte vérifiée.
- **Publication Pages (cause du 404 sur `embarque.js`)** : la dernière publication Pages réussie (`21fd0a3`, 29 nov.) ne contient pas `src/modules/atlas/embarque.js`. Les déploiements suivants sur `main` ont échoué (Node 20 sans `Object.groupBy`, puis liens de la page d’accueil figés en v1.1.6). Ce dépôt corrige ces deux points (`deploy.yml` en Node 22). Il faudra fusionner dans `main` pour republier Pages ; cette fusion reste une décision de l’utilisateur.
- **À vérifier à la main** : installation d’un pack depuis la fenêtre Atlas (une seule fois, puis reprise après coupure).
## D54 — Atlas PC : défauts visuels corrigés, index vérifié (révision 13)

- **Barre latérale** : la largeur des entrées dépend désormais du plus long nom dans la police réelle (74 px au minimum). Un libellé comme « Réglages » ne doit plus être coupé.
- **Fenêtre Atlas** : le titre de chaque pack passe à la ligne au lieu d’être coupé. La liste de propositions reste défilante (D53).
- **Page HOLO, « Rechercher un sujet »** : la liste des résultats est bornée à 240 px ; la recherche reste compacte sous le bouton au lieu d’un grand cadre vide.
- **Mode Atlas** : la voie hologramme a le fond de projection (`#0d151f`) et le filet de séparation (`#5977bdd7`) d’Android (`AtlasProjection`).
- **Index** : `packs-index.json` de `initDV/atlas` v0.7.5 (7 domaines) passe les règles de `parseAtlasPacks`. Le test `checks.cpp` reprend la forme exacte de deux entrées publiées, avec les champs ignorés (`file`, `icon`, `catalog`, `miniatures`).
- **À vérifier à la main** : aspect réel de la barre latérale à 900 px et 1280 px ; fond de la voie hologramme pendant la lecture.

## D55 — Atlas réel : test d’installation des packs publiés (révision 14)

- **Test** : `atlasRealPack` (`linux/tests/checks.cpp`), lancé seulement avec `LECTURA_TEST_ATLAS_REAL=1`. Il ouvre la fenêtre Atlas sur l’index publié par GitHub, installe chaque proposition l’une après l’autre, puis vérifie : un dossier par domaine avec une version installée, des dessins lus et un SVG non vide.
- **Lancement** : manuel uniquement, `gh workflow run linux.yml --ref <branche> -f atlas_reel=true`. Il n’est jamais exécuté à chaque push, pour ne pas dépendre de GitHub pour la CI courante.
- **Limite** : le test vérifie l’installation et la lecture des dessins. Il ne voit pas l’affichage à l’écran (hologrammes pendant la lecture) : à vérifier à la main.

## D56 — Atlas réel : téléchargements en HTTP/1.1 (révision 15)

- **Constat** : le test réel (D55, run `50393133674`) a installé le premier pack puis échoué : « Téléchargement interrompu » ; Qt signalait `qt.network.http2: stream … finished with error: "Connection closed"`. Les flux HTTP/2 de GitHub se coupent pendant les gros ZIP.
- **Choix** : toutes les requêtes Atlas (index et packs) passent en HTTP/1.1 (`Http2AllowedAttribute` à faux). La reprise par plage (`Range`) reste en place pour une coupure réseau réelle.
- **À vérifier** : le test réel (`atlas_reel`) doit installer les sept packs ; sur la machine de l’utilisateur, « Installer » doit aller au bout sans interruption.

## D57 — Atlas réel : reprise refusée, diagnostic (révision 16)

- **Constat** : au run `50395195619`, le premier pack a été refusé (« Téléchargement refusé par le serveur ») et Qt a signalé « must only be called once ». Les logs CI ne sont pas accessibles depuis le sandbox ; le test les affiche dans ses annotations.
- **Choix** : une reprise (plage `Range`) refusée repart une seule fois de zéro, sans plage. Un second refus reste un refus. Chaque refus ou interruption écrit dans la sortie le code HTTP, la reprise demandée, le `Content-Range` ou l’erreur réseau.
- **Test** : le test réel s’arrête dès qu’un statut d’erreur apparaît (plus d’attente de 240 s inutile).

## D58 — Atlas réel : refus de reprise sans abort (révision 17)

- **Constat** : au run `50395195619` (révision 15), le premier pack est refusé puis Qt affiche « must only be called once ». Un refus 416 est une erreur HTTP : Qt la signale, puis notre `abort()` dans le slot `metaDataChanged` en signalait une seconde.
- **Choix** : la réponse refusée n’est plus interrompue par `abort()` ; son corps (court pour un 416) est lu et jeté, et `finished` décide. Un refus repart de zéro une seule fois (D57).
- **Test** : cas 5 de `atlasDownload` : coupure après 20 000 octets, puis le serveur refuse la reprise (416) ; la nouvelle tentative sans plage doit installer le pack. Le serveur local du test sait désormais répondre 416 (`refuseRange`).
- **Limite** : un `206` au mauvais `Content-Range` télécharge son corps entier avant le repli, faute d’`abort()`. Cas rare, à corriger seulement s’il apparaît.
- **À vérifier** : `atlas_reel=true` jusqu’au vert, puis publication `linux-v1.2.1-17`.
- **Révision 18** : même code C++ que la 17 ; l’étape « Atlas réel » échoue si le test est sauté (`SKIP`) ou si son bilan manque, et publie en annotation la ligne « Atlas réel : … » et les `Totals`, lisibles depuis le sandbox.
- **Résultat (run `50472625310`, révision 18)** : test réel vert, « Totals: 3 passed, 0 failed, 0 skipped » ; « Atlas réel : 10 domaines, 650 dessins lus » (le commentaire du test dit encore « sept packs » : à corriger).
- **Publication** : `linux-v1.2.1-18` (run `50473096492`, succès ; pré-version, `.deb` et `.sha256`).

## D59 — Kokoro (bloc 3, étape 4) : moteur, archive et tests (révision 19)

- **Sonde** (CI, lecture seule de l’archive officielle, 132 353 410 o, SHA-256 `72c34723…` vérifié) : entrées du modèle `tokens` INT64 `[1, n]`, `style` FLOAT `[1, 256]`, `speed` FLOAT `[1]` ; sortie `audio` FLOAT ; `sample_rate=24000` ; `voices.bin` = 54 voix × 510 lignes × 256 flottants (28 200 960 o) ; `tokens.txt` = 114 lignes « symbole id ». Absents de `tokens.txt` : `-`, `ɫ`, et les voyelles nasales en un seul caractère (à vérifier en décomposition NFD : voyelle + U+0303).
- **Choix moteur** : ONNX Runtime directement, comme Siwis (pas de sherpa-onnx). Le fichier `kokoro.cpp` garde ses propres aides ORT, pour ne pas toucher le moteur Siwis.
- **Choix archive** : même URL GitHub et mêmes cinq fichiers que sur Android (modèle, voix, symboles, licence, notes). Téléchargement par `ModelDownload` (SHA-256 avant rangement), extraction tar.bz2 (libbz2) dans un fil séparé ; l’archive est supprimée ensuite.
- **Choix phonèmes** : `kokoroIds` (linux/voice/runtime.js) réutilise la phonétisation des autres voix, remet `ɲ` à la place de « nj », décompose en NFD, puis ajoute les pads 0. Écart possible avec le profil KOKORO d’Android (règles propres à Android) : à vérifier à l’écoute.
- **Choix vitesse** : l’entrée `speed` reçoit la vitesse réglée sur PC (1,15 par défaut). Android n’envoie pas de vitesse (1,0) : écart noté.
- **Limites** : une phrase est refusée au-delà de 510 symboles (l’intégration devra la découper) ; une synthèse en cours n’est pas interrompue dans ONNX Runtime (annulation entre deux étapes seulement).
- **Téléchargement** : `ModelDownload` passe en HTTP/1.1 (D56) et ne coupe plus une réponse refusée avec `abort()` (D58) ; cela vaut aussi pour les voix Piper.
- **Tests** : `kokoroTokensAndStyle`, `kokoroArchive` (archive tar.bz2 synthétique : complète, incomplète, taille fausse, tronquée), `kokoroDownloadLocal` (serveur de la recette, empreinte fausse) dans la CI normale ; `kokoroRealSynthesis` seulement avec `kokoro_reel=true` (archive officielle, phrase synthétisée).
- **Pas encore fait (étape 4 suite)** : choix « Siwis · F · Kokoro » dans la liste des voix, état installé, suppression, préparation audio, licences dans « À propos » et `THIRD_PARTY_LICENSES.md`.
- **Correction (run `50474580255`)** : le test réel échouait sur « refusé » parce que `ModelDownload` lisait la réponse `302` de GitHub Releases comme un refus (même défaut que D53 pour Atlas). Une redirection est désormais ignorée ; seule la réponse finale décide.
- **Résultat (run `50474830857`, révision 19, `kokoro_reel=true`)** : compilation et tests verts ; `kokoroRealSynthesis` vert : archive officielle téléchargée, empreinte vérifiée, extraction, phrase « Bonjour, ceci est un test de la voix Kokoro. » synthétisée : 81 600 échantillons, 3,4 s à 24 kHz, crête 0,43. Pas de pré-version : l’étape n’est pas encore utilisable depuis l’interface.
- **À vérifier à l’écoute** : nasales (« on », « an », « un »), « oignon », rythme et vitesse 1,15 ; la voix n’est pas encore branchée à la lecture.

## D60 — Kokoro dans l’application : choix, installation, préparation, licences (révision 20)

- **Liste des voix** : « Siwis · F · Kokoro » (`kokoro-siwis`), troisième après Siwis et Tom, pour garder Siwis comme voix par défaut. Même nom que sur Android. Estelle reste à faire.
- **Installation** : `HdVoiceDownload` délègue à `KokoroDownload` (archive officielle, empreinte vérifiée, extraction, archive supprimée). « Installée » = les cinq fichiers présents et de la bonne taille. « Supprimer » retire ces cinq fichiers.
- **Préparation** : `synthesizeSiwis` appelle `KokoroVoice` quand le projet utilise Kokoro ; l’audio à 24 kHz passe par la même conversion ffmpeg que Siwis.
- **Vitesse : alignée sur Android, 1,00 fixe.** Android n’envoie pas de vitesse à Kokoro. Garder 1,15 aurait donné un rendu et des durées différents d’Android pour une même phrase, sans raison audible. Le curseur de vitesse est donc désactivé quand Kokoro est choisi, avec une info-bulle qui le dit. Les autres voix gardent 1,15.
- **Phrases de plus de 510 symboles** : coupées sur l’espace le plus proche du milieu, les deux moitiés synthétisées puis jointes par 120 ms de silence. Un mot sans espace trop long est refusé. Test réel : une phrase de vingt répétitions (plus de 30 s).
- **Licences** (À propos et `THIRD_PARTY_LICENSES.md`) : Kokoro-82M, moteur et archive Sherpa-ONNX en Apache-2.0 ; voix `ff_siwis` créditée à SIWIS (CC BY 4.0), selon VOICES.md du dépôt hexgrad/Kokoro-82M. **Correction** : les textes disaient que Kokoro utilisait eSpeak NG (GPL) ; c’est faux. La phonétisation vient du G2p de Lectura (MIT) ; les données eSpeak de l’archive ne sont pas installées. eSpeak reste la voix locale de secours.
- **Voix Piper** : aucun réglage ni chemin de synthèse Piper modifié. Les corrections de téléchargement (D58, redirection 302) s’appliquent aussi aux voix Piper, dans les cas de refus et de redirection seulement.
- **Non vérifié** : rendu à l’écoute (nasales, « oignon », coupures aux jonctions, rythme) ; découpage des questions (la prosodie Piper n’est pas appliquée à Kokoro).

## D61 — Cerveau de Lectura (PC) : adaptateur éteint par défaut, sans moteur E5

- **Interrupteur** : case « Cerveau (conseil, désactivé par défaut) » sous le résumé HOLO. Réglage QSettings `cerveauActif`, défaut faux. La clé `LECTURA_CERVEAU_ENABLED` suggérée par le Cerveau n’est pas reprise : Lectura lit ses réglages par QSettings, comme `modeAtlas`.
- **Éteint** : `cerveau::consult` ne renvoie rien et n’appelle jamais le moteur ; aucun texte n’est envoyé. Seule visible : la case, décochée.
- **Point d’appel unique** : `Window::holoUpdatePanel`, après `holo::plan`. Les deux calculs de placements (panneau et chronologie) ne changent pas ; le Cerveau ne peut donc pas déplacer un hologramme.
- **Sans moteur E5** : abstention avec motif. `model_absent` si `CERVEAU_E5_MODEL_PATH` est vide ou absent ; `runtime_absent` sinon. La phrase s’affiche dans le panneau.
- **Garde-fous** (`cerveau::parse`) : version de contrat `1` ; statut et triage connus ; BACKLOG seulement si l’empreinte Atlas de la réponse égale l’empreinte courante, et en contexte technique, avec preuve ; NON seulement avec motif et preuve ; au plus trois propositions, scores entre 0 et 1, et seulement si l’index est valide. Toute anomalie donne « à vérifier ».
- **Empreinte Atlas courante** : non calculée pour l’instant. Aucun BACKLOG n’est donc accepté tant qu’elle n’existe pas (repli sûr).
- **Écart à trancher côté Cerveau** : `INTERFACE-LECTURA.md` (PR #1) décrit une réponse `contract_version / status / triage / proposals`, alors que `data/schemas/contract-v1.schema.json` décrit `input / output` avec `placements / abstentions`. Lectura suit `INTERFACE-LECTURA.md`.
- **Non fait** : Android (CI émulateur lourde, non vérifiable ici) ; moteur E5 et tokenizer (non choisis) ; calcul de l’empreinte Atlas ; reconstruction d’index. Le contrat vient d’une PR non fusionnée.
- **Tests** : `cerveauOffByDefault`, `cerveauParsing`, `cerveauAbstention` dans `checks.cpp`. Non-régression : `lectura-holo-tests` (fixtures du planificateur) inchangé.

## D62 — Empreinte Atlas, moteur E5 (partiel), journal local, plan Android (Cerveau, demande 16)

**1. Empreinte de l’Atlas installé** (`linux/src/atlas_fingerprint.cpp`)
- Méthode : celle du Cerveau (`src/cerveau/candidats/atlas.py`, `_atlas_content_sha256`). SHA-256 de chaque fichier `.json` (manifestes inclus), dans l’ordre des noms : nom UTF-8, octet NUL, contenu, octet NUL.
- Lectura range chaque pack sous son domaine : `<domaine>/<nom du fichier>`. Un domaine = une archive `.zip` installée. Deux archives dans un domaine, ou un pack illisible, donnent une empreinte vide (donc aucun BACKLOG).
- Limites : entrée de plus de 16 Mio ou illisible = empreinte vide. Seuls les `.json` exacts sont lus (sensibilité à la casse, comme `rglob` du Cerveau).
- **Référence** : `b2958d66a9e7e7d99e0afd208f5962342101432b0ac25bcc5a5621aa67ed4cbf`, calculée par la fonction Python du Cerveau sur `linux/tests/fixtures/atlas-empreinte/{alpha,beta}/`. Testée côté C++ (`cerveauAtlasFingerprint`) sur la liste de fichiers et sur les archives `packs/<domaine>/1.0.zip`.
- **Écart à trancher avec le Cerveau** : sa fonction a deux modes qui ne trient pas pareil. Le mode dossier trie les chemins par composants, le mode ZIP trie les noms comme chaînes. Exemple : `alpha.json` et `alpha/fiche.json` ne sont pas dans le même ordre. Lectura suit le mode ZIP. La référence n’utilise pas ce cas.
- **À aligner** : que le Cerveau accepte un Atlas découpé par domaine (`<domaine>/<fichier>`), ce qui suppose la même convention pour son index.

**2. Moteur E5** (`linux/src/cerveau_e5.cpp`) — partiel
- Empreintes épinglées vérifiées avant chargement : poids `dd476dd0…2d88`, tokenizer `0b44a9d7…4c39`, version du tokenizer `ffdcc22a…1461d9f`.
- Préfixes `query: ` / `passage: ` (même règle que l’adaptateur du Cerveau) ; moyenne pondérée par le masque ; normalisation L2 ; dimension 384 ; 256 jetons au plus.
- ONNX Runtime CPU (même chargement que Kokoro). Le constructeur lève un code stable : `model_absent`, `model_sha_mismatch`, `tokenizer_absent`, `tokenizer_sha_mismatch`, `runtime_absent`, `session_error`.
- **Non fait : le tokenizer.** Le tokenizer de multilingual-e5-small est un SentencePiece XLM-R (`tokenizer.json`, 17,1 Mo). Une implémentation exacte n’est pas faite ici : les artefacts ne sont pas accessibles depuis ce bac à sable et aucune référence de jetons ne peut être comparée. `loadTokenizer` renvoie donc rien, et aucun modèle n’est chargé. Il faut choisir la bibliothèque (une binding de `tokenizers` ou un port vérifié contre des jetons de référence).
- **Non fait : l’index.** Aucune construction d’index sur l’appareil : l’abstention donne `index_absent`.
- Le moteur ne tourne donc pas. Le résultat visible reste `à vérifier`, avec le motif exact.

**3. Journal local** (hors Git)
- Réglage `cerveauJournal`, éteint par défaut ; case visible seulement si le Cerveau est allumé.
- Fichier : `cerveau-journal.jsonl` dans le dossier de données de Lectura (`AppDataLocation`). Une ligne par changement de phrase, contexte, empreinte ou décision.
- Champs : `horodatage`, `phrase`, `contexte`, `atlas_sha256`, `model_sha256`, `tokenizer_version`, `index_status`, `status`, `triage`, `reason_code`, `proposals` (`card_id`, `title`, `score`, au plus 3).
- **Attention** : la phrase est écrite en clair dans ce fichier. Il ne quitte pas la machine, mais il contient le texte lu.

**4. Chiffres attendus** (sources : fiche Hugging Face de `intfloat/multilingual-e5-small`, arborescence `onnx/` ; issue #577 pour la latence, à vérifier)
- Poids : `model.onnx` 470 Mo (fp32, 117,65 M de paramètres) ; variantes 235 Mo (fp16) et 118 Mo (int8). La révision épinglée (`dd476dd0…`) n’est pas identifiée ici : elle doit être confrontée à la taille du fichier. `tokenizer.json` : 17,1 Mo.
- Mémoire : poids en mémoire + activations (négligeables à 256 jetons). Estimation : environ 0,6 à 1 Go de RAM pendant l’inférence. À mesurer.
- Temps : 10 à 35 ms par phrase sur CPU selon l’issue #577 (non vérifié ici). Indexation de 500 fiches : environ 5 à 20 s une fois par version d’Atlas (estimation à partir de la même latence).

**5. Android** (plan, non appliqué)
- Réutiliser `OrtLocal.java` (déjà utilisé par Kokoro et Pocket) pour l’E5, avec les mêmes empreintes.
- Classe `CerveauAtlas.java` : même empreinte que le PC, lue depuis les archives Atlas d’Android.
- Point d’appel unique : `MainActivity.holoDiagnostic` / `prefetchHolo`, après `HoloPreplanner.plan`, sans toucher aux placements.
- Réglage `cerveauActif` (défaut faux) dans `db.settings`, comme `holoDelai`.
- Tests : `android/tests/host/CerveauCheck.java`, ajouté au job `atlas-pack.yml` (javac + exécution, avec son filtre de chemins). Aucun asset ajouté : le modèle n’est pas dans l’APK ; l’inventaire de `android.yml` ne change pas.
- Risque : le job `android.yml` lourd (émulateur, APK signé) n’est pas déclenché par ce changement, mais il faut le relancer une fois.

## D63 — Serveur local du Cerveau (PC) : client asynchrone, interrupteur allumé seulement

- **Port** : `CERVEAU_SERVEUR_PORT`, sinon réglage `cerveauPort`, défaut **8765** (demande). **Écart** : la commande `cerveau serveur` du dépôt Cerveau écoute par défaut sur **8766** (`--port`). Il faut lancer le serveur avec `--port 8765` ou régler le port côté Lectura.
- **Hôte fixe** : `127.0.0.1`, sans proxy (`QNetworkProxy::NoProxy`). Aucun nom d’hôte n’est configurable.
- **Éteint** : aucune requête (`requestsStarted()` reste à 0, testé). Une seule case visible, décochée.
- **Asynchrone** : la requête part hors de l’interface. Délai de 60 s (la première analyse peut reconstruire l’index). Une requête remplace la précédente ; une réponse pour une phrase périmée est ignorée.
- **Retombée** : serveur absent (`server_absent`), délai (`server_timeout`), erreur HTTP (`server_error`), réponse illisible (`bad_response`), aucune phrase (`no_lines`), Atlas différent (`atlas_mismatch`). Chacune donne « à vérifier » avec le motif, et le placement de Lectura reste inchangé.
- **Empreinte** : une ligne n’a de proposition que si son `atlas_sha256` égale l’empreinte Atlas de Lectura (D62). Index `à vérifier` : aucune proposition.
- **Journal** : une ligne par phrase renvoyée (top-3, scores, versions, décision), comme en D62.
- **Tests** : `cerveauOffByDefault` (aucune requête), `cerveauServerAbsent` (port fermé → `server_absent`), `cerveauServerReply` (faux serveur sur la boucle locale : méthode, chemin, `Host: 127.0.0.1:port`, corps, lecture des fiches, Atlas différent), `cerveauParseAnalysis`.

**Contrat de réponse utilisé** : `POST /api/analyze` avec `{"text": …, "context": …}` ; réponse `{"results": [{line, text, top3[{id,title,score}], index_state, atlas_sha256, model_sha256, tokenizer_version, reason, decision}]}`. Le serveur actuel ignore `context` et ne renvoie jamais NON ni BACKLOG.

**Points d’API à demander au Cerveau** (non bloquants pour les essais, mais nécessaires avant d’activer) :
1. Port : aligner la valeur par défaut de `cerveau serveur` (8766) avec 8765, ou confirmer le port d’usage.
2. Atlas : le serveur lit `--atlas-dir` (ou `CERVEAU_ATLAS_PATH`, sinon `reference/atlas`). Pour que les propositions soient valides, cet Atlas doit avoir la disposition `domaine/fichier.json` de D62 et la même empreinte que l’Atlas installé dans Lectura. Sinon chaque ligne sera « atlas_mismatch ». Il faut un moyen de connaître l’empreinte attendue (paramètre `expected_atlas_sha256`) ou un résumé de disposition.
3. Contexte : `context` (`auto`, `technique`, `recit`) doit être accepté et pris en compte, pour que Lectura applique la garde BACKLOG en contexte non technique.
4. Contrat : une route qui renvoie le contrat v1 (`contract_version`, `status`, `triage`, `proposals`, `reason_code`) au lieu de la forme interne de `/api/analyze`, conformément à `INTERFACE-LECTURA.md`.
5. Préparation : un point `GET /api/status` avec `index_state` pour éviter qu’une première requête reconstruise l’index pendant l’usage (le serveur le fait actuellement dans `analyze`).
6. Taille : `analyze` accepte 300 lignes au plus par requête. Lectura n’envoie qu’une seule requête par texte affiché ; un texte plus long est refusé par le serveur (`server_error`).

**Vie privée** : le texte ne quitte pas la machine. Le serveur est lié à `127.0.0.1` ; le client ne peut atteindre que ce port ; le contrôle `Host`/`Origin` bloque les requêtes venant d’un navigateur sur un autre site. Limites à connaître : le serveur garde les textes analysés en mémoire jusqu’à son arrêt ; il n’y a pas d’authentification, donc tout processus de ce compte utilisateur peut interroger le port ; le journal local de Lectura écrit le texte en clair si l’option est allumée.

**Android** : reste à faire. Le serveur local n’existe pas sur téléphone, et un serveur sur le réseau local sortirait le texte de l’appareil : à exclure sans décision explicite. Android doit donc utiliser l’encodeur E5 embarqué (`OrtLocal`), ce qui impose le même tokenizer que le PC (décision à prendre pour les deux plateformes), la même empreinte (D62) et le même journal.


## D64 — Cerveau sur Android (étape 1 et journal), hors PC

**Décision de l’utilisateur** : tester le Cerveau d’abord en natif sur Android, pas par USB. Éteint par défaut.

**Fait ici (code et contrôles hôte, `android/tests/host/CerveauCheck.java`, workflow `android-cerveau.yml`)** :
- `Cerveau.java` : fichiers épinglés par le dépôt Cerveau-de-lectura (`e5_onnx.py`) : modèle `dd476dd0…2d88` (révision `6a0d452a…`, chemin `onnx/model.onnx`, 470 Mo sur Hugging Face) ; tokenizer `0b44a9d7…4c39` (révision `ffdcc22a…1461d9f`, `onnx/tokenizer.json`, 17,1 Mo).
- Téléchargement repris (`.part`, `Range`), SHA-256 vérifiée avant renommage, mauvaise empreinte refusée et `.part` supprimé, marque « installé » seulement après les deux fichiers, suppression.
- Interrupteur `DEFAULT_ENABLED = false` ; `usable(switchOn, installed)` : jamais servi si éteint.
- `CerveauJournal.java` : JSON Lines dans le stockage privé de l’app, hors Git, éteint par défaut ; contient le texte analysé (avertissement).

**Non fait** : tokenizer Lectura (attend le fichier de jetons de référence du dépôt Cerveau) ; inférence ONNX ; index ; fenêtres de réglages et de journal (UI) ; test sur téléphone réel.

**Bloquant d’hébergement** : `connection()` n’autorise que `github.com` et les hôtes GitHub (comme les voix). Hugging Face est refusé tant que la décision n’est pas prise (héberger une copie sur une Release GitHub, ou ajouter les hôtes Hugging Face à la liste).

**Empreinte à confirmer** : la page HF ne donne pas le SHA-256 des fichiers ; `dd476dd0…` n’a pas été relié à `model.onnx` (il peut correspondre à une autre variante). Si ce n’est pas le cas, le téléchargement échoue avec « Empreinte SHA-256 inattendue », sans rien installer.

**Index** : aucune empreinte d’index n’est épinglée dans le dépôt Cerveau. Il faut la fixer avant de vérifier l’index sur le téléphone.

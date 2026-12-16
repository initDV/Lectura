# Passation de développement — Lectura

> **État de référence pour la reprise :** branche `arena/d2229c4f-lectura`, issue du commit `39e429522cc715aeda6ce0db9d3eb5690ba1f2fd`, HEAD `10d19801ba89d3e35d868421c29f9b48c4b2a292` (`10d1980`). PR [#2](https://github.com/initDV/Lectura/pull/2), ouverte en brouillon vers `main`. Le worktree contient aussi des changements locaux non commités : **ne pas les écraser ni les mélanger aveuglément aux commits de la PR**.
>
> Les mentions **CONFIRMÉ** désignent des commits, fichiers, checks ou résultats observés. **À FAIRE / À CONFIRMER** désigne du travail qui n’est pas établi par ces preuves. Les anciens rapports restent utiles, mais leurs numéros de build et décomptes sont historiques.

## 1. Contexte général

### Vision et objectifs

Lectura est un outil de lecture et de présentation : une personne écrit ou importe un texte, choisit une voix, puis le voit s’afficher au rythme de la lecture à côté d’un personnage animé et d’un faux terminal. Les fonctions associées incluent projets, sous-titres, audio, captures et vidéo. L’Atlas ajoute des schémas pédagogiques synchronisés à la lecture.

Principes transversaux : produit gratuit, sans compte ni clé d’activation, stockage local, usage hors ligne autant que possible, téléchargement explicite des gros modèles vocaux, attribution/licences conservées, et validations décrites sans transformer un résultat d’émulateur en promesse de fonctionnement universel sur téléphone.

### Plateformes et architecture

| Partie | Stack et limites architecturales |
|---|---|
| **Web / PWA** | HTML, CSS et modules ES natifs, service worker et IndexedDB. La production est construite sans bundler ; Vite sert au développement et aux tests. Les projets et moteurs sont en JavaScript. La voix Piper et les ressources optionnelles ne sont pas toutes incluses dans Git. |
| **Android** | Application **Java native**, `io.github.initdv.lectura`, `minSdk 31` (Android 12), **sans WebView**. Vues, canvas, audio et stockage Android natifs. La compilation CI utilise la plateforme/build-tools Android 37. Les modèles vocaux sont téléchargés à la demande, pas embarqués par défaut dans l’APK. |
| **Linux** | Application native **C++/Qt**, CMake, librsvg et Qt Multimedia/FFmpeg. QuickJS-NG sert à calculer les poses partagées ; il ne fournit pas de navigateur ni d’accès réseau à l’application. Le paquet distribué cible amd64. |
| **Ressources communes** | Dessins/personnages et certaines données sont partagés ou adaptés au build. Le format projet `.lectura` v1 est un contrat commun implémenté séparément par plateforme ; il n’embarque pas le fichier audio. Moteur de lecture, stockage, codecs et présentation restent spécifiques à chaque plateforme. |
| **Atlas** | Source éditoriale et scénarios communs, paquets de données Web et Android distincts. Le Web charge certaines couches à la demande ; Android embarque ses ressources et ne requiert pas Internet pour les dessins Atlas. Les moteurs doivent garder le texte visible si un dessin manque. |

### Dépôt

- **Un seul dépôt Git vérifié :** `initDV/Lectura`, remote `origin` = `https://github.com/initDV/Lectura.git`.
- Aucun autre dépôt distant ou dépôt autonome sous les dossiers de prototypes n’a été constaté. `prototype-atlas/`, `prototype-hologrammes/` et `prototypes/` sont des dossiers du même worktree, pas des projets Git séparés.
- `google_drive/` contient des fichiers locaux de livraison (bundle Git, ZIP, SVG), pas un remote. Le bundle est vérifié, mais sa seule ref pointe sur `c5b48ab9f527fcd1025e975128ef07947a574295`, **pas sur HEAD actuel**.

## 2. État actuel

### Branche, PR et limites du clone

- **CONFIRMÉ :** branche courante `arena/d2229c4f-lectura`; HEAD `10d19801ba89d3e35d868421c29f9b48c4b2a292`.
- **CONFIRMÉ :** PR #2 est ouverte, en brouillon, base `main`, état GitHub `CLEAN`. Ses checks au HEAD documentaire `10d1980` sont verts : compilation Android sans signature (`46990972145`) et Linux/tests/installation du même `.deb` sur Debian 12, Debian 13 et Ubuntu 24.04 (`46990972214`).
- Le titre actuel de la PR, **« Atlas Atelier complet : 5 000 planches, 15 000 fiches »**, est ancien et ne doit pas servir à déduire le catalogue courant. Le catalogue source/build de la branche compte **25 005 fiches**. Le corps de PR contient aussi des références à d’anciens candidats/tests et devra être rafraîchi avant toute demande de revue finale.
- Le clone est **shallow**. La ref locale `main` est `21fd0a35987fe6bb19335ca96b2a60b290bf7a8c`, mais `git merge-base HEAD main` ne renvoie pas de base dans ce clone. Le commit de départ fourni par Arena (`39e4295…`) est accessible : utiliser cette base explicite pour comparer, ou approfondir l’historique avant toute comparaison avec `main`. Ne pas lancer un rebase automatique.

### État produit confirmé dans la branche

- **Atlas partagé : 25 005 fiches** au total dans les sources/builds : 10 000 du Grand Atlas, 5 000 Atelier, cinq fiches Récits et 10 000 de l’Atlas pratique. Les paquets Web/Android ont des formats et tailles différents. Les décomptes plus anciens de 15 000 sont historiques.
- **HOLO Android uniquement : 40 schémas** dans `android/atlas-hologrammes/`, hors catalogue partagé/PWA. Le lot 1 de 20 sujets a été approuvé par l’utilisateur et reste strictement Android ; le lot suivant a également été approuvé. Ne pas ajouter ces 40 schémas au catalogue PWA/partagé.
- **Android :** application native fonctionnelle, Atlas Android, exports et voix HD décrits dans `android/README.md`. Les checks de branche couvrent la compilation sans signature et l’instrumentation sur émulateur API 31 ; cela ne vaut pas test universel sur appareil physique.
- **Linux :** paquet natif décrit dans `linux/README.md`. La CI a installé le même `.deb` sur Debian 12/13 et Ubuntu 24.04.
- **PWA :** build de travail produit avec succès. Le site public/release actuelle reste distincte de cette branche ; aucun déploiement Pages ou nouvelle release n’a été fait dans le cadre décrit ici.
- **Documentation d’entrée dangereusement obsolète :** `README.md` annonce encore 81 tests et donne comme procédure de publication `git remote add origin https://github.com/Rakfyh-debug/lectura.git` puis `git push -u origin main`. Ce n’est pas le dépôt ni la branche de cette session (`initDV/Lectura`, branche fixée `arena/d2229c4f-lectura`). Ne pas exécuter ces commandes; les remplacer par une procédure sûre ou les retirer avant de recommander ce README à un contributeur.
- **Recettes téléphoniques d’âges différents :** `docs/VIDEO-RECETTE-TELEPHONE.md` dit explicitement que le kit doit encore être essayé sur Android physique. `docs/ATLAS-RECETTE-TELEPHONE.md` vise encore le candidat #78 et le pilote 1 200; ce n’est pas le guide de validation du candidat HOLO #102. Il faut le marquer comme recette historique ou le mettre à jour avant de l’utiliser pour la version courante.

### Travail local non commité — à préserver

État observé maintenant : **19 fichiers suivis modifiés et 229 fichiers non suivis**, dont ce document (avant sa création : 19 et 228). Aucun fichier HOLO Android n’est modifié dans le worktree ; ses changements sont déjà dans les commits de la branche. Les changements locaux semblent appartenir à plusieurs sujets distincts :

| Sujet | Chemins suivis modifiés / nouveaux importants | État à retenir |
|---|---|---|
| **Cadrage Atlas gauche/droite dans la PWA** | Modifiés : `src/modules/scene-framing.js`, `src/modules/capture.js`, `src/ui/scene-framing.js`, `src/ui/scene.js`, `src/ui/styles/scene.css`, `src/modules/storage.js`, traductions `src/i18n/{fr-reglages.js,en-settings.js,fr.js,en.js}`. Tests : `tests/capture-atlas.test.js`. Nouveau : `docs/PARITE-ANDROID-PWA.md`. | Le code ajoute un côté personnage en mode Atlas, garde la scène/export cohérents et documente la limite de parité Estelle progressive. Changements locaux, pas encore commités. |
| **Vidéo Web HD / 4K UHD** | Modifiés : `src/modules/recorder.js`, `src/ui/menu.js`, `src/ui/scene-export.js`, `src/ui/scene.js`, les quatre fichiers i18n ci-dessus et `src/modules/storage.js`. Nouveau : `tests/video-qualities.test.js`. | HD reste le défaut; la PWA calcule les dimensions UHD portrait/paysage, demande un débit plus élevé, limite le dessin à 30 i/s et propose un redémarrage HD si l’UHD échoue. Ce n’est **pas** une garantie d’encodage matériel 4K. Tests unitaires/build réussis dans le worktree, pas de validation Chromium/téléphone constatée. |
| **Landing et dossier APKPure** | Modifié : `app/index.html`; modifiés : `distribution/apkpure/Fiche-EN.txt`, `Fiche-FR.txt`, `LIRE-MOI.txt`, `README.md`. Nouveaux : `distribution/apkpure/Verification-APK.txt`, `icone-512.png`, `bannieres/`. | Les liens de téléchargement restent sur la release publique v1.1.6. Le dossier est explicitement un brouillon et ne doit pas être envoyé à APKPure. Pas de captures récentes de l’APK final. Le fichier de vérification local cite encore l’ancien run #96 et ne reflète pas le dernier candidat HOLO connu. |
| **Atlas / études autonomes** | Nouveaux : `tools/atlas-collections.py`, `prototype-atlas/`, `prototype-hologrammes/`, `prototypes/`. | Ce sont des ajouts non commités et séparés de l’application. Les traiter selon leurs propres recettes; ne pas annoncer leur intégration dans Lectura. Le générateur géographique est incomplet (voir §4 et §7). |
| **Fichiers de livraison locaux** | `google_drive/` : `Lectura-arena-d2229c4f-lectura.bundle`, `Lectura-Atlas-Livraison-Elements-Maths.zip`, `aicha.svg`. | Fichiers locaux utiles à préserver, mais pas des sources du build ni un autre dépôt à pousser. Ne pas les ajouter au Git sans raison explicite. |

Le présent fichier `docs/PASSATION-IA.md` est lui-même nouveau et s’ajoute au worktree ; il ne remplace ni ne valide les autres modifications locales.

### Vérifications exécutées sur l’état local courant

- `npm test` : **36 fichiers, 451 tests réussis** (comprend `tests/video-qualities.test.js`). Avertissement non bloquant dans `tests/mediatheque.test.js` : `ReferenceError: indexedDB is not defined`; le processus finit avec code 0.
- `npm run lint` : succès.
- `npm run build` : succès; Atlas 25 005, 973 JSON à la demande, budget du shell gzip respecté. `dist/` est un artefact de build ignoré par Git, ne pas le commiter.
- `git diff --check` : succès. Syntaxe Python de `tools/atlas-collections.py` analysée avec succès, mais **le générateur n’a pas été exécuté**.
- Chromium/Playwright n’a pas pu démarrer dans cet environnement lors des essais antérieurs, faute de `libnss3.so`. La revue visuelle HOLO documentée a donc utilisé Resvg; les vérifications physiques PWA/Android restent distinctes.

Un serveur d’aperçu HOLO est encore actif au port **4173**, servant `android/atlas-hologrammes-preview/`. Il a été démarré avec :

```sh
python3 -m http.server 4173 --bind 0.0.0.0 --directory android/atlas-hologrammes-preview
```

## 3. Travaux réalisés

### Principales livraisons de la branche

- Portage Android natif depuis la référence Web, séparation des moteurs et conservation du contrat `.lectura`; Android n’embarque pas la PWA/WebView.
- Applications Linux et Android documentées dans leurs README dédiés, avec tests et paquets natifs.
- Atlas intégré aux scènes Web et Android; croissance du catalogue jusqu’à **25 005 fiches** et distribution par paquets. Les recettes distinguent tests de préparation, tests d’émulateur et essais physiques.
- Atlas Atelier en cinq séries (5 000 fiches), puis Atlas pratique (10 000); le parcours d’informatique générale comporte une recette dédiée. Voir `docs/ATLAS-ATELIER.md`, `docs/ATELIER-INFORMATIQUE-GENERALE.md` et `docs/ATLAS-PRATIQUE.md`.
- Hologrammes Android ajoutés en deux lots approuvés, **sans intégration au catalogue partagé**. Les gestes et zones ont été recalés; le test en mode avion compare le moteur Android à la référence Web.
- Cadrage, lecture, voix et exports ont fait l’objet de recettes continues; leurs mesures restent spécifiques à l’émulateur/plateforme indiqué dans les rapports.

### Revue HOLO et signature — faits vérifiés

- Commits principaux : `026046c` (premiers 20 schémas), `8d587b6` (lot suivant), `7bd6a12` (gestes/zones), `b79504b` (correction des titres tronqués), `10d1980` (documentation de la revue et de la signature).
- Les **40 SVG Android HOLO** ont été rendus/revus avec Resvg. **12 titres** ont été corrigés; audit final : aucun débordement hors `viewBox`. L’aperçu a été régénéré avec `node android/atlas-hologrammes-preview/generer.mjs`.
- `npm test` (451 tests), lint, `node --check android/atlas-hologrammes-preview/generer.mjs` et `git diff --check` ont réussi dans la revue HOLO. Le run signé Android `46989059223`, sur le code de `b79504b`, a réussi après la revue. Le commit `10d1980` qui suit ne modifie que la documentation HOLO.
- Le candidat signé est un **artefact CI, pas une release publique** : `Lectura-Android-API31+`, artefact `15661774740`, taille APK déclarée **111 830 506 octets**, `versionCode` **67 → 102**, SHA-256 APK `84123ceeb96fd8c48fe637e0289a0abe37339d649bc9bac4070f648d7cf7c303`, SHA-256 du certificat `b6873c0f1a2f447163fb9af7e6f4181280b31fd1f5c45b0535993075b3dc7d8b`. Expiration indiquée : `2027-03-02T22:51:05Z`. Le rapport du plan HOLO indique **25 045 planches rendues et 16 469 animations contrôlées dans l’APK Android** : 25 005 fiches partagées + 40 schémas Android-only. Ce total Android ne change pas le compte partagé/PWA.
- L’APK/ZIP n’a pas été récupéré localement : `gh run download 46989059223` a échoué par `EOF`. Les empreintes et métriques sont celles rapportées par la CI; la vérification locale du binaire final, son `versionName`, une installation sur téléphone et les captures de magasin restent à faire.

### Problèmes rencontrés et solutions retenues

| Problème | Résolution / conséquence |
|---|---|
| `git diff main...HEAD` échoue sans merge-base dans le clone shallow | Comparer à la base explicite Arena `39e4295…` ou approfondir le clone, sans rebase aveugle. |
| Chromium/Playwright absent de fait (`libnss3.so` manquant) | Pour la revue HOLO, rendu Resvg et tests; pour les changements PWA en cours, prévoir une machine/navigateur compatible ou appareil réel. Ne pas présenter Resvg comme un test navigateur. |
| Téléchargement d’artefact Android par `gh run download` et lecture de logs en échec `EOF` | L’artefact reste visible sur GitHub, mais l’extraction locale doit être reprise par une méthode valide avant de compléter `Verification-APK.txt`. |
| `indexedDB is not defined` dans le test médiathèque | Avertissement non fatal : suite verte, mais garder le signalement si le test est retouché. |
| Avertissement CI `actions/upload-artifact@v4` sur Node.js 20 | Dépréciation non bloquante constatée, à traiter séparément. |

## 4. Travail restant — priorités, complexité et dépendances

Les priorités ci-dessous sont une proposition de reprise fondée sur l’état observé. Elles ne valent pas autorisation de publier ou fusionner.

| Priorité | Travail à finir / critère de sortie | Complexité | Dépendances / statut |
|---|---|---:|---|
| **P0 — préservation** | Repartir du worktree existant; inventorier les changements avant édition; ne perdre aucun fichier non commité; ne pas confondre un build local avec une publication. | S | Immédiat. État courant observé : 19 fichiers suivis modifiés et 229 non suivis, dont le présent document. |
| **P0 — sécurité de la documentation** | Corriger/retirer la procédure Pages de `README.md` qui recommande le remote `Rakfyh-debug/lectura.git` et `git push -u origin main`; remplacer par la procédure autorisée pour ce dépôt ou indiquer qu’elle est historique. En même temps, retirer/corriger le compteur « 81 tests ». | F | Bloque une reprise sûre par un autre contributeur; aucune dépendance technique, mais confirmer la procédure de publication avant d’en écrire une nouvelle. Ne jamais exécuter la commande obsolète. |
| **P1 — PWA, cadrage Atlas** | Revoir sur vrai navigateur les deux côtés, tous les axes/tailles, petits écrans, retour Classic, persistance après rechargement et exports PNG/vidéo. Vérifier que texte et personnage restent dans leurs colonnes. | M–H | Le code/tests locaux existent; recette visuelle navigateur indisponible dans le sandbox actuel. Aucun changement au catalogue HOLO partagé. |
| **P1 — PWA, vidéo UHD** | Vérifier HD portrait/paysage et UHD portrait/paysage sur navigateurs/appareils compatibles; échec à la création et à la finalisation, modal de repli HD, arrêt/libération des pistes, audio, dimensions et cadence. Documenter explicitement les appareils/codecs testés. | H | Tests unitaires, lint et build passent; validation matérielle manquante. Le Web ne peut pas garantir la capacité UHD. |
| **P1 — APKPure** | Récupérer l’artefact final voulu; vérifier sur **le fichier APK extrait** le SHA-256, `apksigner --print-certs`, le manifeste compilé (`aapt2 dump badging`), application ID, `minSdk`, `versionName` et `versionCode`. Installer par-dessus une version publique sur Android 12+ sans désinstallation, contrôler données conservées, puis prendre les captures FR/EN demandées depuis cet APK et finaliser la fiche. | H | Bloqué par téléchargement/inspection du binaire et accès à un appareil; les captures récentes manquent. Ne jamais soumettre l’APK actuel sans cette vérification. |
| **P1 — documents PR** | Réactualiser titre/description de PR aux livraisons réellement retenues, au total 25 005 partagé (25 045 rendu Android avec les 40 HOLO), à la recette finale et aux checks courants. Retirer les chiffres de test/candidat obsolètes (p. ex. 445 tests, run #96) seulement après validation de leur remplacement. | F–M | Après stabilisation des lots et du candidat; PR doit rester brouillon tant que l’utilisateur n’a pas autorisé la revue/fusion. |
| **P1 — cohérence de la landing** | Vérifier `app/index.html` (liens, ancres, métadonnées et promesses de fonctions) avec le build Web réellement validé. Garder les liens APK/ZIP vers v1.1.6 tant qu’une nouvelle release n’est pas publiée; ne pas publier les promesses PWA 4K avant validation/merge du lot A. | F–M | Dépend de la validation du lot A et de toute autorisation de déploiement. |
| **P1 — recette Atlas téléphone actuelle** | `docs/ATLAS-RECETTE-TELEPHONE.md` cite encore l’APK #78, `versionCode` 78 et un catalogue de 1 200 fiches. La marquer explicitement comme recette historique ou la refaire pour le candidat choisi : 25 005 fiches partagées + 40 HOLO Android-only (25 045 rendues), en mode avion. | M | Dépend du choix/récupération d’un APK candidat actuel; ne pas suivre l’ancien lien comme validation du candidat #102. |
| **P2 — validation Android physique** | Sur un Android réel : mise à jour par-dessus v1.1.6 et conservation projets/réglages/audio; lecture d’une voix système FR locale et des packs HD téléchargés puis hors ligne; tests des formats audio présents; export HD/MP4/WebM avec son, bibliothèque, galerie/partage; parité portrait/paysage avec barres système/clavier; Atlas hors réseau. Le [kit vidéo téléphone](VIDEO-RECETTE-TELEPHONE.md) demande en plus quatre prises HD/UHD × portrait/paysage, vérification des fichiers/PTS/audio et preuve de refus + repli manuel HD si l’UHD ne passe pas. | H | Dépend d’un appareil Android 12+, d’un candidat exact et des fichiers de recette. Les checks API 31/emulateur ne remplacent pas ces essais. |
| **P2 — documents Android historiques** | Signaler clairement que `docs/ANDROID_FEUILLE_DE_ROUTE.md` décrit encore des phases/builds anciens (dont v29) et que les matrices d’`ANDROID_PARITE.md` sont historiques/à trier; garder les parties encore valides, archiver le reste ou pointer vers une recette actuelle. | F | À faire avant que ces documents servent de checklist de release; vérifier chaque item contre les preuves plus récentes pour ne pas refaire des tests déjà passés. |
| **P2 — générateur Atlas géographique** | Décider si le brouillon doit aboutir à un jeu de collections ou rester expérimental. S’il est poursuivi : ajouter une interface d’exécution, les sources/sommes de contrôle/licences, les tests d’intégrité/sémantique/rendu, et n’écrire les JSON partagés qu’après revue. | H–XL | Le script actuel n’a pas de `main`/CLI; `docs/ATLAS-SOURCES.md` référencé dans son en-tête est absent; il écrit en principe dans `src/modules/atlas/collections/`. Portée éditoriale à confirmer. |
| **P3 — prototypes** | Garder distincts, relire leurs recettes et décider avec l’utilisateur s’ils restent des études, sont livrés en fichiers autonomes ou font l’objet d’un chantier d’intégration séparé. `prototype-hologrammes/RECETTE.md` indique notamment que l’étude ne contient pas encore sa bibliothèque de 40 icônes/entrées ni un texte final de 20 phrases; c’est une limite du prototype, pas un manque de l’Atlas Android intégré. | M–H | Les README indiquent qu’ils ne sont pas intégrés; ne pas supposer une demande d’intégration ou confondre l’étude autonome avec les 40 schémas Android. |
| **P3 — hygiène** | Si souhaité, supprimer le warning non bloquant `indexedDB is not defined` du test médiathèque; suivre la dépréciation Node 20 signalée par `actions/upload-artifact@v4`; confirmer si le bundle de `google_drive/` doit rester un snapshot ancien ou être régénéré pour une livraison. | F–M | Non bloquant; ne pas retoucher les workflows ou générer un bundle tant que ce n’est pas nécessaire. |
| **P3 — publication** | Aucune fusion PR, mise en ligne Pages, création de Release ou soumission APKPure n’est nécessaire pour livrer le présent handoff. N’entreprendre ces actions qu’après autorisation explicite et validation du paquet. | S à la décision, H à l’exécution | PR #2 actuellement en brouillon; landing garde v1.1.6. |

## 5. Division en deux lots parallèles

> Ces deux lots proposés pour la **reprise actuelle** ne sont pas les lots historiques de schémas HOLO. Les lots HOLO 1 et 2 sont approuvés et réalisés; les 40 dessins sont déjà revus comme indiqué plus haut.

### Lot A — Stabiliser et valider les fonctionnalités Web/PWA

**Objectif :** terminer le cadrage Atlas gauche/droite et la qualité vidéo HD/UHD déjà présents dans le worktree, sans toucher aux ressources Android-only HOLO.

**Propriété des chemins :**

- `src/modules/{capture.js,recorder.js,scene-framing.js,storage.js}`
- `src/ui/{menu.js,scene-export.js,scene-framing.js,scene.js,styles/scene.css}`
- `src/i18n/{en-settings.js,en.js,fr-reglages.js,fr.js}`
- `tests/{capture-atlas.test.js,video-qualities.test.js}`
- `docs/PARITE-ANDROID-PWA.md`

**Livrables :** patch Web relu, FR/EN cohérents, tests automatisés, build/lint verts, recette navigateur/device des deux cadrages et des quatre combinaisons de vidéo (HD/UHD × paysage/portrait), notes de validation avec limites explicites.

**À ne pas faire dans ce lot :** modifier `android/atlas-hologrammes/`, ajouter les 40 schémas au catalogue partagé, annoncer une capacité 4K universelle ou implémenter Estelle progressive dans la PWA. Cette dernière exigerait un moteur/lecteur progressif distinct; `docs/PARITE-ANDROID-PWA.md` explique pourquoi ce n’est pas un simple réglage à recopier.

### Lot B — Dossier de diffusion et travaux expérimentaux isolés

**Objectif :** mettre en ordre landing/APKPure et inventorier les prototypes sans bloquer le lot Web; finir la preuve APK seulement si le binaire peut être obtenu et testé.

**Propriété des chemins :**

- `app/index.html`, `README.md`
- `distribution/apkpure/**`
- `docs/ANDROID_FEUILLE_DE_ROUTE.md`, `docs/ANDROID_PARITE.md`, `docs/ATLAS-RECETTE-TELEPHONE.md` et les fiches de recette de diffusion associées
- `prototype-atlas/**`, `prototype-hologrammes/**`, `prototypes/**`
- `tools/atlas-collections.py`
- `docs/PASSATION-IA.md` reste sous la responsabilité du coordinateur de la passation.

**Livrables :** textes et visuels de magasin propres mais conservés comme brouillon tant que le candidat n’est pas vérifié; `Verification-APK.txt` aligné sur l’APK effectivement inspecté; inventaire clair des prototypes/recettes et décision explicite de les laisser séparés ou d’ouvrir plus tard un chantier distinct; générateur géographique soit complété avec sources/tests, soit clairement laissé hors intégration.

**Dépendances/garde-fous :** le travail de copy et d’inventaire peut avancer sans le lot A. La soumission APKPure dépend d’un APK exact, extrait et vérifié, d’un essai de mise à jour sur appareil, de nouvelles captures et de l’accord de publication. Ne jamais télécharger/soumettre la clé de signature. Le générateur ne doit pas écrire dans le catalogue partagé avant d’avoir une CLI, les sources vérifiables et des tests; il ne concerne pas les 40 sujets HOLO Android.

### Pourquoi ce découpage

Le lot A possède le code d’exécution Web et ses tests; le lot B possède le contenu de diffusion et les études autonomes. Leurs fichiers sont largement disjoints et leurs critères de validation différents. Les seules dépendances croisées sont des **portes de sortie**, pas des éditions simultanées du même code : le lot B ne publie aucun APK sans preuve de l’artefact final, et le lot A n’a pas à modifier le dossier APKPure. Si les deux travaux sont menés dans le même worktree, affecter chaque chemin à un seul agent et prévenir avant toute modification d’un fichier partagé.

## 6. Règles concrètes de collaboration Git

1. **Rester sur la branche de session.** Ne pas renommer, changer, créer ou pousser une autre branche. Les commits éventuels vont sur `arena/d2229c4f-lectura`; push éventuel seulement vers `origin/arena/d2229c4f-lectura`.
2. **Inventorier avant d’agir :** `git status --short`, `git branch --show-current`, `git rev-parse HEAD`, puis `git diff -- <chemins concernés>`. Refaire l’inventaire avant chaque commit.
3. **Préserver le worktree :** proscrire `git reset --hard`, `git clean -fd`, `git checkout -- <fichier>` sur un fichier modifié et toute régénération qui écrase les données locales sans copie/revue. Ne pas faire `git add .` ni `git add -A`; ajouter les chemins possédés explicitement. Les dossiers `google_drive/`, prototypes et ressources de diffusion sont non suivis, pas du « bruit » à nettoyer.
4. **Propriété des fichiers :** Lot A possède `src/`, les deux tests top-level dédiés et `docs/PARITE-ANDROID-PWA.md`; Lot B possède `README.md`, `app/index.html`, `distribution/apkpure/`, les recettes Android historiques à remettre en cohérence, les prototypes et le script de génération. Le catalogue `src/modules/atlas/collections/*.json`, les workflows `.github/` et le présent document sont des zones de coordination : ne pas les changer en parallèle sans accord explicite du coordinateur.
5. **Synchronisation :** avant un changement de lot ou un commit concurrent, annoncer les chemins touchés et relire `git status`. Une seule personne résout une collision; l’autre suspend ses modifications sur le même fichier. Garder les changements applicatifs et la documentation/artefacts dans des commits séparés quand c’est pratique.
6. **Validation minimale avant commit :** `git diff --check`; pour le lot Web, `npm test`, `npm run lint`, `npm run build`; pour Android, utiliser le check sans signature `bash android/build.sh --check`/CI; pour Linux, suivre `linux/README.md` et le workflow Linux. Déclarer quels contrôles n’ont pas été exécutés et pourquoi.
7. **Commits ciblés et transparents :** message qui décrit le changement; ne pas inclure `dist/`, APK/ZIP, modèles vocaux, captures temporaires ou fichiers locaux personnels. Ne pas amender/réécrire les commits déjà poussés sans demande explicite.
8. **PR et publication :** gérer la PR via `gh`. Conserver la PR #2 en brouillon jusqu’à autorisation de l’utilisateur; ne pas fusionner, déployer Pages, créer une Release ou soumettre à APKPure par déduction. Si une action de fusion/fermeture est un jour demandée, respecter la procédure d’outil GitHub prévue pour le numéro explicite de PR.
9. **Secrets :** le keystore permanent demeure dans les secrets GitHub. Ne jamais chercher à lire, demander, copier ou commiter le keystore ou son mot de passe. L’empreinte publique est dans `android/signing-cert.sha256`.

## 7. Informations critiques, contraintes et pièges

### Décisions explicites de l’utilisateur

- Les **20 sujets du lot HOLO 1 sont approuvés**, mais leur intégration reste limitée à Android : **pas d’ajout au catalogue partagé/PWA**.
- Le lot HOLO suivant est approuvé. L’utilisateur a exigé la revue des SVG restants **avant toute signature**. Cette revue de 40 SVG est désormais faite et le candidat signé a passé l’API 31. Si un SVG est ajouté ou modifié, refaire et consigner la revue complète avant de déclencher un nouveau workflow signé.
- La compilation peut être lancée à tout moment. La consigne de poursuite reste : **finir les tâches engagées, ne pas s’arrêter en laissant un travail annoncé comme terminé alors qu’il ne l’est pas**. Cela ne vaut pas autorisation de publier/fusionner.

### Signature, release et APKPure

- Release publique Android actuelle : **v1.1.6**, commit `44a81584eb682f0de31bee53066e5de8dd37234e`, APK 71 689 122 octets, SHA-256 `5bfe618c4dc2c71b9aff3f84ca46c6bb474839119d4b8247276624ba40defbdb`.
- Certificat permanent attendu : SHA-256 `b6873c0f1a2f447163fb9af7e6f4181280b31fd1f5c45b0535993075b3dc7d8b` (fichier source `android/signing-cert.sha256`). Une mise à jour se teste **par-dessus**, jamais en désinstallant pour contourner un problème de signature/version.
- Le candidat HOLO signé (#102, run `46989059223`) est un artefact CI disponible sur GitHub, mais son téléchargement a échoué localement. Les mesures de CI ne remplacent pas l’examen du fichier APK extrait, l’installation sur appareil ni des captures récentes.
- `distribution/apkpure/README.md` marque à juste titre le dossier comme brouillon; `Verification-APK.txt` et certains textes doivent être mis à jour à partir de l’APK choisi. Le dossier ne contient pas les captures Android finales; **ne pas soumettre**. La landing `app/index.html` doit continuer de pointer vers v1.1.6 tant qu’une nouvelle version n’est pas vérifiée/publiée.
- Le build signé est séparé du build/check sans signature. Aucun APK n’est produit localement sans SDK et dépendances configurés; la clé n’est pas locale. La CI gère les workflows signés. Une compilation non signée est permise; lancer un workflow signé seulement si le besoin est réel et, en cas de nouveau SVG, après revue.

### Catalogue et contenu

- Les **25 005 fiches** sont le nombre de la branche source/build, pas le titre ancien de la PR ni une preuve que cette branche a été publiée.
- Les 40 schémas Android HOLO sont hors de ce total partagé. Ne pas confondre `prototype-hologrammes/` (étude autonome de rendu) avec `android/atlas-hologrammes/` (40 schémas intégrés à Android).
- Le générateur local `tools/atlas-collections.py` se termine actuellement dans des fonctions de génération de territoires (200), cours d’eau (180) et lacs (164). Il ne contient ni parsing CLI ni appel `__main__`, et sa doc `docs/ATLAS-SOURCES.md` n’existe pas. Il pointe `OUT` vers `src/modules/atlas/collections/`. Ne pas le lancer après avoir ajouté arbitrairement un appel, ni écraser des collections partagées : d’abord spécifier les sources, licences, identifiants, tests et l’accord de portée.
- Les prototypes Atlas, Hologrammes, visages, mouvements et voix Siwis ont leurs propres README/recettes. Ils décrivent des bancs d’essai, pas une livraison produit. Le prototype vocal Siwis indique que D (« huit heures trente ») a été retenu à l’écoute pour ce passage; cela ne signifie pas que cette correction ou le banc million de mots a été intégré à l’application.

### Limites de preuve et documentation historique

- Émulateur Android API 31 ≠ test de téléphone ARM64; Linux CI ≠ validation de pilotes/audio sur toute distribution; dimensions UHD ≠ garantie d’encodage 4K.
- Les docs `docs/ANDROID_FEUILLE_DE_ROUTE.md` et `docs/ANDROID_INVENTAIRE.md` contiennent un historique (phases/builds/états Pro d’ancienne époque). Les lire pour les décisions et limites, pas comme tableau de bord actuel. `android/README.md`, les workflows/checks récents et les runs de la branche décrivent l’usage opérationnel courant.
- La description actuelle de PR mentionne d’anciens candidats et **445 tests**; le worktree local mesuré ici a **451 tests**. Mettre les chiffres à jour seulement après avoir rejoué les checks correspondants.
- Le build local génère `dist/` (ignoré). Les artefacts volumineux/données/prototypes restent hors Git selon les conventions existantes.

## 8. Démarrage recommandé de la prochaine conversation

### Ordre de lecture

1. Ce fichier `docs/PASSATION-IA.md`, puis `git status --short` : comprendre les changements non commités avant toute action.
2. `README.md`, `docs/ARCHITECTURE.md`, `docs/DECISIONS.md` : vision, limites et frontière entre partage/contrat/plateforme.
3. `docs/ANDROID_PARITE.md`, `docs/ANDROID_FEUILLE_DE_ROUTE.md`, `docs/ANDROID_INVENTAIRE.md`, `android/README.md`, `linux/README.md` : lire les rapports historiques avec les précautions du §7.
4. `docs/ATLAS-CATALOGUE.md`, `docs/ATLAS-PAQUETS.md`, `docs/ATLAS-PWA.md`, `docs/ATLAS-ATELIER.md`, `docs/ATLAS-PRATIQUE.md` : nombre courant, données, recette et paquetage.
5. `android/atlas-hologrammes-preview/PLAN-SUJETS.md`, `android/atlas-hologrammes/` et `android/atlas-hologrammes-preview/` : limites Android-only, revue visuelle et état de signature.
6. Examiner les diffs du **lot attribué seulement**. Lot A : fichiers `src/`, `tests/capture-atlas.test.js`, `tests/video-qualities.test.js`, `docs/PARITE-ANDROID-PWA.md`. Lot B : `app/index.html`, `distribution/apkpure/`, puis les README/RECETTE sous `prototype-atlas/`, `prototype-hologrammes/`, `prototypes/`. Ne pas démarrer par `git add`.
7. Avant de poursuivre le lot B, décider si `tools/atlas-collections.py` est réellement demandé; si oui, définir sa source/licence et compléter son contrat avant toute génération.

### Contrôle de départ recommandé

```sh
git status --short
git branch --show-current
git rev-parse HEAD
git diff --check
npm test
npm run lint
npm run build
```

Résultats observés à la présente passation : 451 tests, lint, build et `git diff --check` réussis. Le prochain contrôle Web restant est visuel sur navigateur/appareil compatible. Pour consulter les checks PR sans modifier la branche : `gh pr checks 2`.

### Questions à ne poser que si elles bloquent le lot concerné

- Le générateur géographique doit-il devenir une nouvelle collection du catalogue partagé, ou rester un prototype local ? Ne pas décider cela par inférence.
- Quel APK exact l’utilisateur souhaite-t-il préparer pour APKPure, et dispose-t-on d’un téléphone Android 12+ pour tester sa mise à jour et prendre les captures ? En attendant : brouillon uniquement.
- Les prototypes autonomes doivent-ils rester des livrables séparés ou faire l’objet d’un chantier d’intégration ultérieur ? Leur état actuel n’autorise aucune intégration implicite.

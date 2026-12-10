# Aïcha et les lectrices dans Lectura

Le catalogue partagé reprend les dessins articulés des cinq lectrices. Dans l’application, elles jouent sur le texte et la source du projet ouvert, pas sur une vidéo préenregistrée.

## Atelier des poses, sans installation

```sh
node tools/preview-poses.mjs 5173
```

Ouvrir l’aperçu dans le navigateur. L’atelier utilise les dessins et le rig de la scène ; il n’est pas empaqueté dans la PWA ou l’APK.

- **Gestes** : choisir une lectrice et une figure, puis **Jouer**, **½×** ou **Au repère**. **Gros plan** rapproche la main sans modifier la pose.
- **Expressions** : choisir **Joie**, **Colère**, **Tristesse** ou un des 38 profils dans la liste. Le gros plan est identique d’une lectrice à l’autre. **En parlant** permet de voir la même expression au fil d’une réplique, sans son. `?expression=triste` ouvre directement la vue du visage.

| Intention | Mouvement |
| --- | --- |
| Repos | Un pied légèrement avancé, le poids reporté sur une jambe. La main vient à la hanche dans une attente suffisamment longue. |
| Explication | « Voici… », « par exemple… » : une paume présente, l’autre main prend appui sur la hanche. « Deux options… », « d’un côté… » : deux paumes à des hauteurs différentes ; les yeux changent de côté avant le buste. |
| Petit geste d’attente | Aïcha et Monique ajustent leur monture. Sans lunettes, Charlotte, Doriane et Prisca effleurent le tissu sur le côté de la cuisse. |
| Divertissement | « Bravo », « et voilà », « hourra » : légère flexion préparatoire, puis les mains s’ouvrent de façon décalée, avec un sourire. Pas de saut. |

La cage thoracique se tourne en profondeur sans entraîner tout le bassin ; les manches et le vêtement suivent leur projection. La paume suit le vêtement : à la ceinture de Charlotte et un peu plus haut sur le blazer de Monique, que la main s’appuie à gauche ou à droite. Le poignet s’incline sans entraîner la manche. Le pouce se replie, l’index et le majeur suivent le flanc, l’annulaire et l’auriculaire se courbent davantage. Une petite ombre apparaît au contact. En attente, le coude et la main libre se relâchent. Le même index articulé touche la monture. Les pieds restent fixes dans le décor sauf lors d’un pas. La marche a priorité sur les figures amples et une réplique trop courte peut n’entraîner qu’un regard ou une expression.

## Essayer la PWA standard

```sh
npm run build
npm run preview -- 4202
```

Dans la scène : **Paramètres → Personnages**, choisir l’une des cinq lectrices ci-dessous, **Robot Lectura** ou **Robot rouge**, puis **Retour à la scène**. Saisir son propre texte et choisir **Menu → Aperçu sans son**, ou sélectionner une voix puis appuyer sur **Lire**. La voix **Lectura HD · Siwis** peut être installée dans **Paramètres → Voix** si le modèle est proposé (`npm run voice` avant la construction si nécessaire).

| Personnage | Style |
| --- | --- |
| Aïcha | Personnage articulé d’origine, avec lunettes |
| Monique | Classique : chignon, lunettes dorées et blazer prune |
| Prisca | Deux houppettes bouclées, bomber cobalt, pantalon cargo et baskets montantes |
| Charlotte | Rétro : carré cuivré, béret, marinière et pantalon évasé |
| Doriane | Sportive : queue de cheval haute, coupe-vent citron vert et chaussures de course |

Les cinq lectrices partagent le même rig et les animations liées au texte, à la voix et à l’attente. La monture détermine la variante du petit geste d’attente. Les deux robots conservent leurs dessins et leurs animations. Les expressions se règlent par phrase dans **Personnages** ou se forcent avec **E** dans la scène.

Le profil facial peut tenir toute une phrase, même entre deux changements de geste. La colère resserre les paupières et les lèvres ; la joie remonte les commissures et les joues ; la tristesse relève le centre des sourcils, abaisse le regard et retombe aux commissures. En cours de parole, les visèmes gardent la main sur l’ouverture des lèvres, notamment sur **M**, **B** et **P**. En mouvements réduits, le visage reste expressif sans inclinaison ni déplacement du regard.

Texte utile pour vérifier le salut, la marche, le silence et la reprise :

```text
Bonjour, moi c’est Aïcha ! Je m’avance pour te montrer le chemin qui traverse le quartier, puis je m’arrête au premier carrefour.
# Elle écoute un instant avant de reprendre.
Tu viens au marché ? Oui, je vais te montrer le chemin.
```

La ligne `#` défile sans être prononcée. Même sans ponctuation, une phrase longue est divisée en groupes de mots pour répartir les regards et les hochements. Les mains n’accompagnent que certains groupes, avec des temps de repos entre les gestes. En parlant, les mains restent généralement sous la poitrine ; le coude amorce le geste, puis la paume et les doigts suivent. Le salut, la réaction joyeuse et l’ajustement des lunettes ont une amplitude propre. Une longue lecture, une pause assez longue ou une mention explicite peuvent lancer quelques pas **vers l’avant**. La caméra accompagne Aïcha : elle reste centrée, tandis que les dalles et les lumières du couloir reculent en perspective. Le balancement des bras accompagne la marche, puis le décor reste à la position atteinte. Les gestes et le décor suivent le temps de lecture, sans rallonger la source audio. **Personnages → Mouvements** règle l’amplitude (`Calme`, `Normal`, `Vif`).

Même sans lecture, Aïcha respire, cligne des yeux et change d’appui. La banque commune aux cinq lectrices ajoute **100 clips originaux** : 15 questions, 20 gestes de parole, 15 appuis/jambes, 15 jeux du visage, 15 microgestes, 10 transitions et 10 ponctuations. Les courbes de `motion-clips.js` sont chargées après le premier plateau sur le Web ; le build Android sérialise la même banque dans `mouvements.json`. Aucun modèle 3D ni fichier de capture de mouvement n’est nécessaire.

Les clips de parole sont pondérés par l’intention et la ponctuation. Les petits gestes, espacés de 5 à 15 s, se superposent sans refaire une marche ou forcer une expression. La monture n’est ajustée que sur les dessins qui en ont ; sinon l’animation vise le vêtement. Le choix est déterministe au temps source avec un délai entre répétitions. Ni les visèmes ni la piste audio ne sont modifiés. Les deux robots gardent leur propre animation. Les mouvements du rig de base, comme le redressement après un silence, suivent toujours le calage de lecture.

**Arrêter** la ramène au départ ; à la fin d’une lecture elle continue d’attendre sur place. Une **Pause** conserve la pose à l’image près, tout comme la dernière image d’un export. **Réduire les animations** (dans Lectura ou dans le système) coupe aussi ces mouvements.

### Références pour la démarche

- [Jacquelin Perry, *Normal Gait*](https://www.oandplibrary.org/alp/chap13-01.asp) : double appui entre deux pas, déroulé du talon vers la pointe. Dans le rig, le point de contact reste fixe dans le décor, même quand la cheville pivote. Le pied qui avance rase le sol plutôt que de monter à chaque pas.
- [Collins, Adamczyk et Kuo, 2009](https://pubmed.ncbi.nlm.nih.gov/19640879/) : balancement des bras en opposition. Les bras d’Aïcha avancent et reculent près du corps, pas de côté.
- [Bruening et al., 2020](https://pubmed.ncbi.nlm.nih.gov/32817696/) : les amplitudes observées varient, notamment selon la vitesse et la taille. Les pas intermédiaires d’Aïcha se posent plus près de l’axe sans croiser les pieds ni décrire d’arc vers l’extérieur. Le bassin accompagne chaque appui sans balancer le buste. C’est un choix d’animation pour Aïcha, pas un modèle unique de démarche féminine.
- [Repères de dessin de figure](https://www.proko.com/course-lesson/human-proportions-average-figure) : les manches et leurs articulations ont une longueur intermédiaire entre le premier dessin et la version aux bras longs. Au repos, les coudes sont près de la taille et les doigts arrivent au haut des cuisses. Les manches sont affinées dans le rig, sans déplacer les articulations ni allonger les bras. La profondeur ramène les gestes ouverts vers le spectateur plutôt que de déployer les bras jusqu’au bord du cadre.

## Catalogue commun PWA et Android

- `characters/index.json` liste les sept personnages dans l’ordre du menu. `npm run build` et `android/assets.mjs` n’empaquettent que leurs fiches et dessins référencés. Le précache PWA comprend ces mêmes fichiers, dont les deux dessins distincts de Robot Lectura (vignette et scène).
- Les cinq dessins validés sont repris à l’octet, y compris la première version de Prisca. Pour un projet créé avec un personnage retiré, les deux applications affichent Robot Lectura sans réécrire l’identifiant du personnage ni modifier le texte ou les médias.
- Le rig 2,5D Web est dans `src/modules/aicha/` ; Android utilise `AichaMotion`, `AichaGeometry`, `AichaRig` et `AichaStage` sur Canvas natif. Vignette avec les mêmes courbes SVG au repos, scène et export avec le rig animé. Les chemins des deux robots restent distincts.
- Les fiches peuvent préciser `appuiHanche: [x, y, surVeste]` en coordonnées du dessin (`x` positif, symétrique, `surVeste` facultatif). La cible suit la transformation du pantalon par défaut ou celle du blazer. Les 38 profils `visages.js` sont lus par le rig Web et QuickJS/Linux ; le build Android les sérialise dans `expressions.json`.
- Les visèmes sont estimés d’après le texte et modulés par l’enveloppe des audios courts (≤ 60 s et ≤ 10 Mio à analyser). Pour les longs fichiers, le niveau est pris sur la lecture sans charger l’intégralité de l’audio en mémoire. Sur la PWA, une voix système ne fournit pas de piste à exporter ; Android utilise le WAV synthétisé localement par une voix compatible.
- Les échantillons d’animation, appuis, visèmes et enveloppes Web sont produits par `android/tests/{aicha,lips}.mjs`, puis comparés au port natif par l’instrumentation Android.

## Une réplique, plusieurs émotions

Essaie « J’ai cru que tu ne viendrais pas… mais te voilà ! » avec Aïcha ou Monique. L’inquiétude reste lisible au début ; pendant l’ellipse, les yeux et les sourcils bougent en premier. Le sourire vient sur « te voilà ». Dans l’atelier, **Réplique** (ou `?replique=1`) propose trois repères au même cadrage, sans voix à télécharger.

La piste faciale garde le début neutre tant que le premier indice n’a pas été dit. La voix et les gestes ne lui prêtent plus un sourire ou un froncement par défaut. Des tournures comme « je ne m’y attendais pas », « ne t’inquiète pas » ou « ouf » donnent respectivement la surprise, un air rassurant et le soulagement. « Le son grave monte lentement », « le mot “triste” » et « je ne suis pas triste » n’entraînent ni inquiétude, ni fatigue, ni sourire de rebond. Une question ouverte donne un air curieux ; une question fermée sans autre indice, un air pensif. Ces règles locales et le lexique ne prétendent pas comprendre l’ironie. Le build Android embarque les mêmes tournures que le Web et Linux (`intentions.js`).

La ponctuation faible et les ellipses peuvent réunir deux segments courts du même propos **uniquement pour le visage** ; on ne change ni les sous-titres, ni le son, ni les visèmes. La position du mot est estimée dans le temps parlé de son segment, avec la carte de prononciation sur Android si elle existe. L’aperçu, les sauts et les exports utilisent la même piste. Dans **Personnages**, « Auto » affiche le premier indice utile ; les changements suivants se voient en lecture. Le réglage par phrase et l’expression forcée (y compris « Neutre ») restent prioritaires. En mouvements réduits, seuls le visage et la parole changent, sans lever le menton ni déplacer le regard.

### Expliquer en lisant

```text
Je vais vous expliquer le principe. D’abord, ouvrez le menu, puis choisissez un fichier.
Par exemple, on met le texte d’un côté et les images de l’autre côté.
Le son grave monte lentement. À cet instant, je ne m’y attendais pas. Ouf, tout va bien.
```

Pendant la parole, « expliquer » ou « par exemple » ouvrent la paume, « d’abord » et « puis » ponctuent les étapes de l’index, et « d’un côté… de l’autre » déplacent le regard et mettent les paumes en balance. Le bras se prépare avant le repère et revient au repos. Ces gestes gardent leur place face aux gestes génériques et aux pas automatiques. Les explicatifs n’imposent plus tous un appui à la hanche ; « voici » garde ce geste de présentation distinct. Aucun grand geste n’est ajouté sur un mot trop bref pour faire l’aller-retour.

## Cadrage sur téléphone

Sur la PWA, en portrait jusqu’à 480 px, la scène donne toute la largeur aux personnages et place le terminal dessous. Elle utilise aussi ce cadrage jusqu’à 720 px si le rapport largeur/hauteur est d’au plus 3:5. Sur Android, les mêmes seuils en dp agrandissent le personnage mais gardent le terminal à droite, derrière lui. Sur un écran court le dock reste visible pendant que le contenu défile. En mode Atlas sur Android, **Personnage à gauche / Personnage à droite** place le personnage en face du cadre texte/HOLO, sans le chevaucher. La taille maximale tient dans la largeur choisie : réduis la largeur HOLO pour libérer de la place. La PWA conserve ses deux colonnes initiales. **Scène** sur Android réunit la taille, le choix **Calmes / Normaux / Vifs** et l’enregistrement ; les réglages s’appliquent sans arrêter la lecture. Le salut, la présentation et les gestes d’explication tiennent plus longtemps au repère, sans modifier la durée du son. Le PNG et la vidéo reprennent la composition du plateau, sans filmer l’interface ni étirer le dessin.

## Recette PWA et Android

1. `npm run lint` et `npm test` ; les tests vérifient les appuis, les longueurs des membres, la coordination des nouvelles figures, l’avance monotone, la projection des dalles, les visèmes et la réduction des animations. Sans lancer de lecture, attendre plusieurs fenêtres de 5–15 s et observer regards, appuis et petits gestes. Les clips et leurs instants varient par personnage. Pour voir le redressement sans marche, faire précéder la toute première phrase d’un commentaire `#` d’environ deux secondes. Les pieds et le décor ne bougent pas pendant le regard ni le redressement.
2. Essayer l’aperçu silencieux et Siwis avec le texte ci-dessus, puis avec une seule longue phrase sans ponctuation. Mettre en pause en pleine marche : le personnage et le décor doivent se figer ensemble. Hors des champs de saisie, faire **→** puis **←** (±5 s) et retrouver la même pose au même endroit. Essayer aussi un WAV importé et des sous-titres datés.
3. Tester le portrait en 320–430 puis à 600 × 1243 (px sur le Web, dp sur Android). Vérifier le terminal dessous sur le Web, à droite sur Android, puis tourner en paysage. Tester aussi sur ordinateur et avec **Réduire les animations** dans Lectura et dans le système : pas de locomotion ni de défilement, mais les lèvres restent animées.
4. Capturer un PNG depuis le menu et une vidéo depuis **Scène** sur Android (ou le menu sur le Web). Le PNG doit garder la position du décor à la capture ; la vidéo repart du début, sans filmer les commandes. Sur Android, modifier la taille du personnage et la largeur du terminal pendant la prise, puis vérifier ces changements dans la vidéo. Contrôler aussi le mouvement du sol, le son avec Siwis ou un fichier, et la lecture depuis **Mes vidéos**.
5. Après une première visite complète, recharger hors ligne, retrouver Aïcha et relancer l’aperçu. Avec Siwis installé à l’avance, synthétiser un texte inédit hors ligne. Vérifier aussi le pas et le cadran du Robot Lectura, et le choix d’un autre personnage.

Pour contrôler le cadrage des sept personnages dans Chromium, lancer `npm run build && npm run preview -- 4202`, puis dans un second terminal :

```sh
recette=$(mktemp -d)
npm install --prefix "$recette" --no-save playwright@1.57.0
"$recette/node_modules/.bin/playwright" install chromium
cp tests/manual/portrait.mjs "$recette/"
node "$recette/portrait.mjs" http://localhost:4202/
```

Avec l’atelier lancé :

```sh
cp tests/manual/atelier-{poses,visages}.mjs "$recette/"
node "$recette/atelier-poses.mjs" http://localhost:5173/
node "$recette/atelier-visages.mjs" http://localhost:5173/
```

Ces recettes contrôlent les cinq figures, le contact des deux côtés et l’ombre sur le tissu, les 38 expressions par lectrice, la parole, les repères, le ralenti, le cadrage mobile, les mouvements réduits et le rendu sur Canvas.

Pour Android, utiliser le [circuit signé](../android/README.md) et le test API 31 avant distribution. Un essai sur téléphone réel reste utile pour la voix système et les encodeurs disponibles.

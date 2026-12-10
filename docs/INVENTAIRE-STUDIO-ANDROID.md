# Inventaire fonctionnel — studio Android paysage

État établi par inspection de l’interface native, des routes Android, des préférences et des menus. Ce relevé sépare les fonctions disponibles des éléments annoncés mais encore inactifs ; il ne prétend pas qu’une compilation ou une recette sur émulateur a été exécutée.

## Parcours du studio

| Zone | Fonctions disponibles en paysage |
| --- | --- |
| Barre supérieure | Titre du projet, format vidéo, cadrage, plein écran, export vidéo, menu **Plus** et accès aux réglages. Annuler/rétablir restent affichés mais désactivés. |
| Texte | Édition directe du texte, clavier et surlignage de la phrase active pendant la lecture. Les fonctions de projet et d’import/export restent dans **Plus**. |
| Perso | Sélection immédiate parmi les personnages du catalogue, émotion ponctuelle, liste complète d’émotions, émotions automatiques, geste, voix et bascule HOLO. Le lien **Expression par phrase** ouvre l’éditeur détaillé existant. |
| Caméra | Ratios 9:16, 1:1 et 16:9, cadrage avancé, mode capture/masquage des commandes, zoom et aide rappelant que le ratio d’export ne dépend pas de l’orientation du téléphone. |
| Décor | Fond uni, couleur de fond du projet et éclairage de scène. La bibliothèque de décors est identifiée comme future et n’est pas cliquable. |
| Son | Choix de voix, réglages vocaux complets, import audio, volume, silence, gain Estelle, vitesse de lecture et préférence Estelle progressive. La bibliothèque d’ambiance sonore reste future et désactivée. |
| Chronologie | Lecture/pause, arrêt, sauts de cinq secondes, position/durée et barre de recherche. Les options audio détaillées et le zoom sont dans **Son** et **Caméra** pour garder une chronologie compacte. L’état de rendu progressif reste visible dans le panneau paysage. |
| Menu Plus | Enregistrer le projet, ouvrir la bibliothèque de projets, importer du texte ou des sous-titres, exporter un fichier `.lectura`, SRT ou VTT, basculer Atlas, aperçu silencieux, capture PNG, plein écran, export vidéo et bibliothèque des vidéos. |

Le panneau paysage peut être placé à gauche ou à droite ; une encoche latérale impose le côté sûr. Le repli portrait conserve son éditeur et son dock. Les formats de sortie 9:16, 1:1 et 16:9 restent indépendants de la rotation.

## Inventaire des préférences

Le bouton Réglages de la barre ouvre le tiroir natif également utilisable en paysage. Le sous-écran vocal est aussi accessible directement depuis **Son**.

| Rubrique | Réglages et outils présents |
| --- | --- |
| Personnages | Catalogue des personnages, activation des émotions automatiques, intensité des mouvements et expressions manuelles par phrase. |
| Voix | Moteur/voix, lecture progressive d’Estelle, gain Estelle, vitesse, hauteur, volume, écoute d’un exemple et outils de téléchargement/gestion des voix HD. La hauteur peut être indisponible pour certains moteurs HD. |
| Application | Langue française/anglaise, thème d’application et réduction des animations. |
| Avancé | Titre, thème, police, taille et vitesse du terminal ; mode présentation ; couleurs de décor ; dictionnaires de mots personnalisés ; mesure du stockage, protection et libération du cache HD ; version. |
| À propos | Tutoriel, catalogue Atlas, téléchargements, confidentialité, licences et journal de diagnostic. |
| Export | Le menu d’export expose les réglages vidéo existants, dont la qualité HD/UHD ; les dimensions conservent les ratios portrait, carré et paysage. |

## Éléments repérés et complétés dans le studio

L’inventaire a révélé que quelques commandes présentes dans le parcours portrait n’avaient pas d’équivalent direct dans le premier studio paysage. Elles sont maintenant réintégrées dans leur onglet naturel :

- **Arrêt, sauts ±5 s et recherche** dans la chronologie ;
- **Vitesse, volume, silence et lecture progressive** dans Son ;
- **Zoom rapide** dans Caméra, en plus du curseur ;
- **Choix du personnage, émotions automatiques et accès aux expressions par phrase** dans Perso ;
- **état de préparation Estelle** visible dans le panneau paysage ;
- contrôles reparentés lors des rotations afin de conserver leur disponibilité au retour en portrait.

Les préférences générales ne sont pas toutes dupliquées dans les onglets de scène : elles restent atteignables depuis le tiroir Réglages. Les réglages de hauteur, moteur HD, dictionnaire, stockage et apparence du terminal sont volontairement gardés dans leurs écrans de préférences spécialisés.

## Limites fonctionnelles actuelles

Ces éléments ne doivent pas être confondus avec des fonctions terminées :

- Annuler et rétablir sont visibles mais désactivés ;
- ajouter une réplique, gérer plusieurs scènes et disposer d’une chronologie multi-scènes ne sont pas implémentés ;
- bibliothèque de décors et bibliothèque de sons d’ambiance désactivées ;
- import et export SRT/VTT existent, mais il ne s’agit pas encore d’un éditeur de sous-titres avec une piste d’édition dédiée.

## Vérification

`StudioChecks` couvre désormais les interactions ajoutées, les commandes de lecture, les six onglets, les préférences vocales, les insets/rotation et les cinq preuves prévues. Les ratios sont également vérifiés aux dimensions HD/UHD.

La validation syntaxique des sources peut être effectuée localement, mais la compilation Java et la recette instrumentée restent à exécuter dans un environnement équipé du JDK et de l’Android SDK/Build Tools du projet. Voir aussi [Parité Android / PWA](PARITE-ANDROID-PWA.md) pour le périmètre Web préexistant.

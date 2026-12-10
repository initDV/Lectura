# Proposition Android — sujets d’hologrammes et échantillon

**État : lots 1 et 2 intégrés à la source Android uniquement (40 schémas distincts) ; revue des 40 dessins, déclencheurs, zones, trajectoires et lisibilité visuelle terminée.** Les fiches et SVG sont dans `android/atlas-hologrammes/`, empaquetés séparément dans `assets/atlas-hologrammes/` puis ajoutés au catalogue natif ; ni la PWA ni son Atlas partagé ne sont modifiés. Les tests verrouillent la visibilité des déclencheurs, les zones bornées et les trajectoires contenues dans leur zone. Les 40 SVG ont été rendus en 420 × 248 et relus visuellement ; douze titres trop longs ont été corrigés, et aucun débordement de texte hors du `viewBox` ne subsiste. L’aperçu autonome a été régénéré. Le lot 1 a été compilé et signé ; sa mesure CI reste **111 799 715 octets (106,62 Mio)** pour l’APK complet.

Après cette revue, le lot 2 a été recompilé et signé avec succès dans le [workflow Android 46989059223](https://github.com/initDV/Lectura/actions/runs/46989059223), sur le commit `b79504b`. L’APK fait **111 830 506 octets (106,65 Mio)** ; SHA‑256 : `84123ceeb96fd8c48fe637e0289a0abe37339d649bc9bac4070f648d7cf7c303`. Le certificat identique à la version publique v1.1.6 a l’empreinte SHA‑256 `b6873c0f1a2f447163fb9af7e6f4181280b31fd1f5c45b0535993075b3dc7d8b` (versionCode **67 → 102**). La recette Android 12 a rendu hors ligne **25 045 planches** et contrôlé **16 469 animations**. Artefact GitHub Actions `Lectura-Android-API31+`, ID `15661774740`. L’Atlas partagé/PWA reste à **25 005** fiches.

## Constat de capacité

Le catalogue source actuel contient **25 005 planches**. Le calcul préliminaire à partir des ressources Android compressées donne environ **1,34 Ko par planche** en moyenne ; passer de 107 à 200 Mo demanderait donc de l’ordre de **70 000 nouvelles planches** comparables. C’est une extrapolation, pas une mesure d’un nouvel APK. Une telle quantité n’est acceptable que si chaque fiche apporte une notion réellement distincte et vérifiable : aucune déclinaison de gabarit ni donnée répétée ne sera créée pour remplir l’APK. Pour chaque lot ultérieur, les sujets seront groupés après contrôle d’unicité ; le poids de l’APK signé sera mesuré après chaque build, et l’ajout s’arrêtera dans la plage 200–230 Mo uniquement si des sujets distincts et valides le justifient. Si les sujets valides ne suffisent pas, le build sera arrêté sans gonflage artificiel.

L’environnement de travail n’a pas de SDK Android ni de clé de signature locale. Les compilations et signatures passent donc par le workflow Android signé de la branche ; aucune clé ni aucun mot de passe n’est demandé ou recopié.

## Inventaire initial des sujets par domaine

Les sujets marqués **[LOT 1]** et **[LOT 2]** sont les quarante dessins montrés dans `index.html` et intégrés au catalogue Android natif. Les autres lignes restent une réserve à rechercher et comparer aux 25 005 fiches partagées et aux 40 schémas Android déjà présents ; ce n’est pas une promesse de générer des variantes ni une liste exhaustive de 70 000 sujets.

### Scripting et automatisation

- **[LOT 1]** Bash `coproc` : les deux canaux du coprocesseur et `$NAME_PID`.
- **[LOT 1]** Make : graphe de dépendances, horodatages et reconstruction minimale.
- **[LOT 2]** File d’attente Python `asyncio` : réveils, attente et timers sur un seul event loop.
- PowerShell : objets du pipeline, sélection de propriétés et sérialisation en bout de chaîne.
- **[LOT 2]** Descripteurs hérités : ouverture, `CLOEXEC`, `exec` et fermeture après lancement.
- **[LOT 2]** `xargs -0` : transmission de noms contenant espaces et retours à la ligne.
- **[LOT 2]** État d’un générateur Python : `yield`, reprise, valeur envoyée et fermeture.
- Compilation incrémentale : invalidation par empreintes d’entrées et cache de résultats.

### Cybersécurité et pentesting autorisé

- **[LOT 1]** Pentest encadré : autorisation, liste d’actifs, exclusion explicite, preuve horodatée, rapport et contre-vérification.
- **[LOT 1]** Passkey WebAuthn : défi aléatoire, origine, signature de l’authenticator et vérification serveur.
- Attestation de build : source, SBOM, empreinte d’artefact et validation à la livraison.
- **[LOT 2]** PKCE : vérificateur local, challenge transmis et échange du code OAuth.
- **[LOT 2]** CSP par nonce : réponse HTML, nonce par réponse et scripts autorisés.
- Rotation d’un secret CI : émission courte, utilisation, révocation et journal d’audit.
- **[LOT 2]** Réponse à incident : alerte, conservation de preuve, triage, confinement et restauration.
- Matrice de flux réseau autorisés : zones, ports nécessaires et refus par défaut.

### Environnement Linux

- **[LOT 1]** User namespace : traduction `uid_map` entre identifiants hôte et identifiants du namespace.
- **[LOT 1]** Activation systemd par socket : listener détenu par `.socket`, démarrage de `.service` et FD transmis.
- **[LOT 2]** Montage ext4 en mode `data=ordered` : journal de métadonnées et ordre des écritures de données.
- **[LOT 2]** `epoll` : inscription d’un FD, notification de disponibilité et lecture jusqu’à `EAGAIN`.
- **[LOT 2]** Affinité CPU et masque de processeurs : thread, cpuset et ordonnanceur.
- Hiérarchie systemd utilisateur/système et portée d’une unité transitoire.
- Cache de pages : pages propres, pages sales et écriture différée.
- **[LOT 2]** Espace de noms de montage : propagation privée, partagée et esclave.

### Bureau, applications et logiciels

- **[LOT 1]** Wayland : rendu d’un buffer, `commit`, callback de frame et retour de présentation.
- **[LOT 1]** Calc : graphe de dépendance des cellules et recalcul topologique des cellules modifiées.
- **[LOT 2]** Portail Flatpak de sélection de fichiers : demande, autorisation ponctuelle et URI reçue.
- CUPS : file d’impression, filtre, backend et périphérique.
- Boucle d’événements d’une application : thread UI, tâche de fond et retour sur le thread UI.
- **[LOT 2]** Propriété du presse-papiers Wayland : offre MIME, propriétaire et transfert à la demande.
- Export PDF : polices incorporées, sous-ensemble de glyphes et rendu sans police installée.
- Espaces de travail : fenêtre, écran logique et changement de focus clavier.

### Pages Web et rendu logiciel

- **[LOT 1]** Page Web : DOM, CSSOM, styles calculés, layout, paint et composition.
- Contexte d’empilement CSS : `z-index` local, contexte parent et ordre de peinture.
- Graphe ES modules : imports, modules partagés et élimination du code inaccessible.
- **[LOT 2]** HTTP/3 : flux QUIC indépendants et perte d’un paquet sans blocage de tous les flux.
- **[LOT 2]** Source map : position du code minifié reliée à la source originale.
- Accessibilité Web : DOM, arbre d’accessibilité, nom calculé et action du lecteur d’écran.
- Cycle d’un worker : message, tâche, réponse et annulation.
- **[LOT 2]** Cache HTTP : clé de cache, `Vary`, validation conditionnelle et réponse `304`.

### Matériel informatique

- **[LOT 1]** CPU : pipeline, dépendance de données, forwarding et purge après erreur de prédiction.
- **[LOT 1]** DDR5 : deux sous-canaux de 32 bits, rang, groupe de banques, ligne et commandes ACT/RD/PRE.
- **[LOT 1]** Disque dur : tête, piste, secteur, course radiale et attente de rotation.
- **[LOT 1]** PCI Express : entraînement du lien et largeur négociée entre port et endpoint.
- VRM multiphase : MOSFETs, inductances, phases décalées et rail CPU.
- GPU : fragments, test de profondeur Z et élimination des surfaces cachées.
- **[LOT 2]** SSD NVMe : file de soumission, contrôleur, FTL et pages NAND.
- USB-C Power Delivery : rôles, détection CC et contrat de tension/courant.

### Réseau filaire et Wi‑Fi

- **[LOT 1]** RJ45 / T568B : ordre des huit broches et paires torsadées exactes.
- **[LOT 1]** Wi‑Fi 802.11 DCF : nœud caché, RTS/CTS, NAV, backoff et ACK.
- **[LOT 2]** VLAN 802.1Q : identifiant VID, priorité PCP et port d’accès/trunk.
- **[LOT 2]** DHCPv4 : découverte, offre, demande et accusé de bail.
- Neighbor Discovery IPv6 : sollicitation, annonce et cache voisin.
- PoE : paires de données, détection de signature et alimentation du PD.
- **[LOT 2]** DNS récursif : délégation, cache positif/négatif et TTL.
- TCP : fenêtre annoncée, ACK cumulatif et retransmission après expiration.

### Claude, ChatGPT et Gemini

Les schémas portent sur des **parcours d’usage conceptuels**, pas sur une architecture interne non publique, et n’emploient aucun logo officiel.

- **[LOT 1]** Claude : documents d’un projet, échange, création d’un artefact et relecture.
- **[LOT 1]** ChatGPT : demande, appel d’outil, résultat de l’outil et réponse de suivi.
- **[LOT 1]** Gemini : texte et médias horodatés comme entrées multimodales, puis sortie utilisateur.
- Vérification humaine des citations : source, extrait pertinent et contrôle dans le document d’origine.
- Contexte de conversation : consigne, pièces sélectionnées, résumé de continuité et réponse.

### Animé — codes visuels originaux

Aucun personnage, costume, emblème ou composition identifiable d’une œuvre existante ne sera repris.

- **[LOT 1]** Feuille d’exposition : poses clés, intervalles, intercalaires et mouvement de caméra autour d’une forme abstraite.
- Découpage storyboard : raccord de direction et position de l’axe entre deux plans.
- Cellulos : fond, décor, personnage original et compositing par couches.
- Impact frame : silhouettes originales, durée très courte et lignes de vitesse.
- Parallaxe : couches de décor défilant à des vitesses distinctes.
- Palette de scène : valeur, température et contraste avant/après changement d’éclairage.
- Synchronisation labiale : groupes de formes de bouche notés sur une feuille de temps sans reprendre de modèle existant.
- Animatique : durée des plans, silence, entrée musicale et coupe.

### Création de contenu TikTok

Les visuels expliquent la fabrication d’un clip vertical, sans logo ni interface officielle copiée.

- **[LOT 1]** Montage 9:16 : accroche, contexte, payoff, sous-titres, battements de coupe et appel à l’action.
- Zones de sécurité : sujet, texte et boutons système/plateforme à ne pas recouvrir.
- Sous-titres : segmentation, durée d’affichage et contraste sur image mobile.
- Synchronisation au rythme : waveform, marqueurs de temps et coupes sur les temps forts.
- Audio : piste de voix, piste musicale autorisée et mixage final.
- Verticalité : ligne des yeux, espace de tête et recadrage d’un plan large.
- Mesure de rétention : courbe observée et points de sortie, sans prétendre connaître l’algorithme.
- Série éditoriale : promesse d’épisode, continuité et variation réelle de sujet.

## Vérifications prévues avant chaque ajout complet

1. Vérifier le sujet, sa terminologie et ses sources ; refuser les doublons de noms, d’alias ou de dessin avec l’Atlas partagé de 25 005 fiches et tous les schémas HOLO Android déjà intégrés.
2. Dessiner une scène dédiée au phénomène, pas un gabarit rempli d’autres étiquettes. Pour Claude/ChatGPT/Gemini, rester sur l’expérience observable et les concepts publics.
3. Ajouter les nouvelles fiches dans une source **Android uniquement**, avec IDs distincts ; ne pas modifier `src/modules/atlas` ni les fichiers PWA.
4. Construire et signer sur le workflow Android de la branche, contrôler la signature, le SHA‑256, le manifeste et les dessins, puis mesurer le fichier APK réel après le lot.
5. Poursuivre seulement si le lot reste dans la plage de poids visée et passe la revue d’unicité ; arrêter au premier seuil 200–230 Mo atteint.

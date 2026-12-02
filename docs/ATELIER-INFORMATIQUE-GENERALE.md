# Atelier pratique — informatique générale

## Fil rouge : préparer et livrer l’inventaire informatique d’une petite association

Ce parcours relie les notions au lieu d’énumérer des mots-clés : on prépare un poste, on range des données d’inventaire, on vérifie son réseau, on protège les informations, puis on contrôle et transmet un petit service Web. Il traverse **matériel, système, fichiers, logiciels, réseaux, sécurité, données, programmation, Git, tests et cloud**. Il réutilise 24 HOLO déjà présents dans l’Atlas : **aucune nouvelle planche n’est comptée**.

Les gestes de sécurité sont défensifs : données fictives, mises à jour, accès minimaux, chiffrement et restauration. L’exercice ne demande ni accès à un réseau tiers, ni installation d’un outil d’attaque, ni publication de données personnelles.

## Texte à essayer dans Lectura

Copie le texte ci-dessous dans le Lecteur, active **Atlas**, puis lance **Aperçu sans son**. L’introduction et la conclusion restent volontairement en texte simple ; les 24 phrases du milieu déclenchent les HOLO, dans l’ordre.

```text
On prépare un poste pour suivre le matériel d’une petite association.
Le processeur informatique exécute les instructions des programmes.
La comparaison entre mémoire vive et stockage clarifie le rôle de chaque composant.
Le système d’exploitation coordonne le matériel et les applications.
Une arborescence de fichiers organise les documents du projet.
Le gestionnaire de paquets installe les outils nécessaires.
Les permissions de fichier déterminent qui peut lire ou modifier un document.
Une mise à jour de sécurité corrige une vulnérabilité connue.
Le réseau local relie le poste au routeur et aux autres appareils.
Une adresse IP identifie le poste sur le réseau.
La résolution DNS retrouve le serveur à partir du nom du service.
Un certificat TLS aide à vérifier l’identité du serveur pendant la connexion.
L’authentification à deux facteurs ajoute une seconde preuve à la connexion du compte.
Le principe du moindre privilège limite les droits accordés à chaque compte.
Le chiffrement du stockage protège les données en cas de perte de l’appareil.
Une sauvegarde hors ligne permet de récupérer les fichiers après une panne.
Le code source décrit les opérations du programme de suivi.
La base de données conserve la liste des équipements et leur état.
Une requête SQL paramétrée recherche un équipement à partir d’une valeur saisie.
Un test unitaire vérifie les calculs avant la livraison.
La commande git fetch récupère les références du dépôt distant.
GitHub Actions exécute les tests à chaque changement proposé.
L’infrastructure cloud fournit les ressources nécessaires pour héberger le service.
Une page web adaptative affiche l’inventaire sur téléphone et ordinateur.
L’interface utilisateur rend la liste compréhensible pour l’équipe.
Le poste est prêt à être documenté et transmis à l’équipe.
```

### Repères du parcours

| Étapes | Notions mises en image |
| --- | --- |
| 1–3 | Processeur, mémoire vive et stockage, système d’exploitation |
| 4–8 | Organisation des fichiers, gestion des logiciels, permissions et mises à jour |
| 9–12 | Réseau local, adresse IP, résolution DNS et certificat TLS |
| 13–16 | Double authentification, moindre privilège, chiffrement et sauvegarde hors ligne |
| 17–21 | Code source, base de données, requête paramétrée, test unitaire et `git fetch` |
| 22–24 | GitHub Actions, cloud, page Web adaptative et interface utilisateur |

## Mise en pratique : un inventaire fictif, du fichier à la sauvegarde

1. **Prépare un dossier de projet** et un fichier `inventaire.json`. Utilise des données fictives ; n’y inscris ni mot de passe, ni adresse privée, ni numéro de série réel.

   ```json
   [
     {"id":"POSTE-01","type":"portable","systeme":"Ubuntu","etat":"actif"},
     {"id":"TEL-01","type":"test","systeme":"Android avec Termux","etat":"atelier"}
   ]
   ```

2. **Valide le format** avec Python, s’il est installé : `python3 -m json.tool inventaire.json` sous Linux/macOS/Termux ; `py -m json.tool inventaire.json` sous Windows. Dans une copie du fichier, enlève une virgule et observe l’erreur, puis corrige-la. N’envoie pas l’inventaire à un validateur Web si les données ne sont pas publiques.
3. **Repère le système et le réseau** de ton propre appareil dans ses réglages : système d’exploitation, connexion au réseau local et adresse IP. Utilise un site HTTPS que tu es autorisé à consulter pour observer les informations de son certificat TLS ; ne scanne pas d’autres appareils.
4. **Protège et sauvegarde le projet** : installe les mises à jour, active le second facteur sur les comptes qui le proposent, n’accorde que les droits nécessaires, puis fais une copie hors ligne. Vérifie la sauvegarde en restaurant une copie vers un autre dossier.
5. **Transmets un changement contrôlé** : conserve un fichier d’exemple dans un dépôt Git que tu contrôles, regarde l’état et le diff avant de partager. Si le dépôt distant est le tien, `git fetch` récupère ses références sans publier les fichiers locaux. En extension, une CI GitHub Actions peut valider le JSON à chaque proposition de changement ; n’y mets que les données fictives.

## Contrôle de reconnaissance

Le texte est également une fixture de test, pas une suite de déclencheurs injectés dans l’application. Le test reconstruit les **26 segments**, vérifie les **24 identifiants HOLO attendus dans leur ordre**, et contrôle que l’introduction et la conclusion restent sans dessin. Il vérifie aussi les variantes citées, négatives, interrogatives, un titre et une phrase contenant deux notions concurrentes : aucun HOLO ne doit s’y imposer.

```sh
npm test -- tests/atlas-informatique-generale.test.js
```

Les vérifications par segment et la parité Android utilisent le même parcours :

```sh
npm test -- tests/atlas-informatique-generale.test.js tests/atlas-pratique.test.js
d=$(mktemp -d)
node android/tests/fixtures.mjs "$d/fixtures.json"
```

Le contrôle du calage ne prouve pas que chaque phrase convient à tout lecteur ; les fiches restent consultables dans **À propos → Catalogue Atlas** et leurs phrases d’essai qualifiées peuvent être copiées séparément. Le parcours utilise le catalogue local et se lit hors ligne.

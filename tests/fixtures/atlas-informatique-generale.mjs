// Parcours transversal, fondé sur un cas réel et testé contre le catalogue complet.
export const introductionInformatiqueGenerale = 'On prépare un poste pour suivre le matériel d’une petite association.';

export const etapesInformatiqueGenerale = [
  ['Le processeur informatique exécute les instructions des programmes.', 'processeur'],
  ['La comparaison entre mémoire vive et stockage clarifie le rôle de chaque composant.', 'tech-ram-stockage'],
  ['Le système d’exploitation coordonne le matériel et les applications.', 'systeme'],
  ['Une arborescence de fichiers organise les documents du projet.', 'informatique-systemes-arborescence-de-fichiers'],
  ['Le gestionnaire de paquets installe les outils nécessaires.', 'informatique-systemes-gestionnaire-de-paquets'],
  ['Les permissions de fichier déterminent qui peut lire ou modifier un document.', 'informatique-systemes-permissions-de-fichier'],
  ['Une mise à jour de sécurité corrige une vulnérabilité connue.', 'informatique-cyber-mise-a-jour-de-securite'],
  ['Le réseau local relie le poste au routeur et aux autres appareils.', 'reseau-local'],
  ['Une adresse IP identifie le poste sur le réseau.', 'informatique-reseaux-adresse-ip'],
  ['La résolution DNS retrouve le serveur à partir du nom du service.', 'tech-resolution-dns'],
  ['Un certificat TLS aide à vérifier l’identité du serveur pendant la connexion.', 'informatique-reseaux-certificat-tls'],
  ['L’authentification à deux facteurs ajoute une seconde preuve à la connexion du compte.', 'informatique-cyber-authentification-a-deux-facteurs'],
  ['Le principe du moindre privilège limite les droits accordés à chaque compte.', 'informatique-cyber-moindre-privilege'],
  ['Le chiffrement du stockage protège les données en cas de perte de l’appareil.', 'informatique-cyber-chiffrement-du-stockage'],
  ['Une sauvegarde hors ligne permet de récupérer les fichiers après une panne.', 'informatique-cyber-sauvegarde-hors-ligne'],
  ['Le code source décrit les opérations du programme de suivi.', 'code-source'],
  ['La base de données conserve la liste des équipements et leur état.', 'base-sql'],
  ['Une requête SQL paramétrée recherche un équipement à partir d’une valeur saisie.', 'atelier-defense-parametres'],
  ['Un test unitaire vérifie les calculs avant la livraison.', 'test-unitaire'],
  ['La commande git fetch récupère les références du dépôt distant.', 'atelier-git-fetch'],
  ['GitHub Actions exécute les tests à chaque changement proposé.', 'atelier-pratique-github-actions'],
  ['L’infrastructure cloud fournit les ressources nécessaires pour héberger le service.', 'cloud'],
  ['Une page web adaptative affiche l’inventaire sur téléphone et ordinateur.', 'web-mobile'],
  ['L’interface utilisateur rend la liste compréhensible pour l’équipe.', 'interface'],
];

export const conclusionInformatiqueGenerale = 'Le poste est prêt à être documenté et transmis à l’équipe.';
export const texteInformatiqueGenerale = [introductionInformatiqueGenerale,
  ...etapesInformatiqueGenerale.map(([texte]) => texte), conclusionInformatiqueGenerale,
].join('\n');
export const projectionsInformatiqueGenerale = etapesInformatiqueGenerale.map(([, id]) => id);

// Contrôles négatifs et ambiguïtés : aucune de ces phrases ne doit afficher un HOLO.
export const exclusionsInformatiqueGenerale = [
  'On ne montre pas le processeur informatique.',
  'Que montre le réseau local ?',
  'On cite « résolution DNS » sans l’illustrer.',
  'Le code source n’est pas développé ici.',
  'Le réseau local et l’adresse IP sont deux notions du projet.',
  'Titre : sauvegarde hors ligne',
];

export const casInformatiqueGenerale = [
  ...etapesInformatiqueGenerale,
  ...exclusionsInformatiqueGenerale.map(texte => [texte, null]),
];

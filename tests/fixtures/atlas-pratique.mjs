// Nouveau texte de vérification, distinct de l’extrait Kali de la conversation.
// Lecture ordinaire, pas le texte des notices ni une liste de déclencheurs.
export const textePratique = `Dans **Kali Linux**, la base Debian est adaptée avant la publication d’une image.
Un logiciel open source est redistribué selon les conditions de sa licence.
Pour x86-64 et ARM, on choisit des images différentes.
Avec Kali Purple, la collecte centrale met les journaux à disposition du triage.
Kali NetHunter accompagne certains usages sur Android.
La machine virtuelle garde un disque invité distinct du système hôte.
Je prépare ensuite le projet de démonstration.
Une source APT deb822 sépare ses champs sur plusieurs lignes.
Le cycle de publication Ubuntu distingue les éditions intermédiaires des LTS.
PRoot Distro dans Termux utilise le noyau Android.
Un paquet Termux jq servira à lire les données JSON locales.
Le dépôt GitHub reste distinct de la copie de travail.
GitHub Actions répartit les étapes entre deux jobs.
Le code de sortie d’un script shell peut valoir zéro alors que le texte produit indique sept.
Le guide indique Node fs readFile pour ouvrir un fichier.
La présentation reprend.`;

export const projectionsPratique = [
  'atelier-pratique-kali-debian', 'atelier-pratique-linux-ouvert', 'atelier-pratique-linux-architectures',
  'atelier-pratique-kali-purple', 'atelier-pratique-kali-nethunter', 'tech-machine-virtuelle',
  'atelier-pratique-debian-sources-deb822', 'atelier-pratique-ubuntu-lts-intermediaire',
  'atelier-pratique-termux-proot-distro', 'atelier-pratique-termux-jq', 'atelier-pratique-github-depot',
  'atelier-pratique-github-actions', 'atelier-pratique-scripts-code-sortie', 'atelier-pratique-node-fs-readfile-fonction',
];

export const casPratique = [
  ['Le projet utilise **Kali Linux**.', 'atelier-pratique-kali-debian'],
  ['On conserve l’ancienne image de machine virtuelle Kali.', 'atelier-pratique-kali-vm-image'],
  ['On essaie Debian Backports pour ce paquet.', 'atelier-pratique-debian-backports'],
  ['Ubuntu autoinstall lit la configuration.', 'atelier-pratique-ubuntu-autoinstall'],
  ['On représente le contrôle requis par GitHub Actions.', 'atelier-pratique-github-actions'],
  ['On initialise le projet avec Go strings Cut.', 'atelier-pratique-go-strings-cut-fonction'],
  ['On déplace la date avec Java time LocalDate plusMonths.', 'atelier-pratique-java-java-time-localdate-plusmonths-methode'],
  ['On compare avec Python pathlib PurePath relative_to.', 'atelier-pratique-python-pathlib-purepath-relative-to-methode'],
  ['On cite « Kali Purple » dans le texte.', null],
  ['On ne montre pas le dépôt GitHub ici.', null],
  ['Quelle image Kali ARM ?', null],
  ['Titre : source APT deb822', null],
  ['Le dépôt GitHub et une session live Kali sont deux choses distinctes.', null],
  ['Ils ont nommé plusMonths et readFile.', null],
];

// Vingt phrases propres à cet essai, dans l’ordre de lecture. Les attendus
// sont écrits indépendamment de la sélection Web et sont repris sur Android.
const phrases = [
  ['Dans cet atelier, la commande grep garde uniquement les lignes qui contiennent le mot thé.', 'grep', 1],
  ['Sur ce dessin, les deux lignes de thé arrivent à la sortie du filtre.', 'grep', null],
  ['On utilise la recherche avec find pour repérer les dossiers à partir du point de départ.', 'find', 2],
  ['Les doublons adjacents se rejoignent en une ligne, et les doublons éloignés restent séparés.', 'uniq', 2],
  ['Le diff unifié oppose les lignes de l’ancienne version aux lignes de la nouvelle version.', 'diff', 1],
  ['Dans la dérivation en T, la commande tee écrit le même contenu à deux endroits.', 'tee', 1],
  ['Dans le document en ligne du shell, le texte qui précède le délimiteur final alimente la commande.', 'here-doc', 1],
  ['La recherche dans PATH s’arrête au premier exécutable retenu pour ce nom.', 'path', 1],
  ['Le code de retour du shell rend possible une seconde étape lorsque la première renvoie zéro.', 'sortie', 2],
  ['Le lien symbolique conserve l’ancien chemin quand sa cible change de nom.', 'lien-symbolique', 1],
  ['Au point de montage, les fichiers du volume deviennent accessibles depuis le dossier choisi.', 'montage', 1],
  ['Le masque de création umask retire certains bits des droits demandés à la création.', 'umask', 1],
  ['Le miroir APT fournit la copie d’un dépôt synchronisé.', 'miroir', 2],
  ['Le stockage partagé Termux reste soumis à une autorisation Android.', 'stockage-termux', 1],
  ['ARP apprend l’adresse MAC de la machine B sur le lien.', 'arp', 2],
  ['La limite MTU inclut les en-têtes dans la taille totale.', 'mtu', 2],
  ['L’étiquette [arbre: atelier > notes] sert ici de repère de lecture.', null, null, 0],
  ['Je note la commande « uname » dans le cahier de l’atelier.', null, null, 3],
  ['Le mot-clé « terminal » est recopié dans le glossaire.', null, null, 4],
  ['Est-ce que le protocole ARP et le lien symbolique font la même chose ?', null, null],
];
export const ID_RECETTE_LINUX = 'atelier-linux-20-phrases';
export const texteLinux = phrases.map(([texte]) => texte).join('\n');
export const casLinux = phrases.map(([texte, cle, niveau, formePrototype]) => ({
  texte, id: cle ? `atelier-linux-${cle}` : null, niveau, formePrototype,
}));
export const exclusionsLinux = [
  'Le protocole ARP et le lien symbolique sont présentés ensemble.',
  'On ne montre pas le protocole ARP.',
  'On cite « commande grep » dans le manuel.',
  'ARP circule dans le manuel.',
  'ARP est cité ; l’adresse MAC appartient à cette machine.',
  'ARP figure ici, mais l’adresse MAC ne fait pas partie de cet exemple.',
  '$ commande grep',
  '# miroir APT',
  'Titre : protocole ARP',
];

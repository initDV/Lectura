// @ts-check
// text-clean.js : prépare le texte collé avant la lecture, l'affichage et le choix des hologrammes.
// On préserve :
//  - « $ » en début de ligne : commande terminal, affichée en entier (jamais prononcée) ;
//  - « # » en début de ligne : commentaire terminal, affiché en entier (jamais prononcé) ;
//    ces lignes ne subissent aucun retrait de Markdown : « * », « _ » et « ` » y restent tels quels ;
//  - les accents, les guillemets, les puces « • », les emojis.
// On convertit :
//  - lettres grasses, italiques, script, gothiques, etc. du bloc Unicode « alphanumériques mathématiques »
//    (U+1D400 à U+1D7FF, ex. « 𝐠𝐫𝐚𝐬 » ou « 𝘪𝘵𝘢𝘭𝘪𝘲𝘶𝘦 ») → lettres normales (ex. « gras », « italique ») ;
// On retire :
//  - « ## » à « ###### » en début de ligne (titres Markdown, texte conservé et prononcé)
//  - gras/italique (**x**, __x__, *x*, _x_) → x
//  - code inline `x` → x
//  - fences ``` → rien
//  - liens [texte](url) → texte
//  - images ![alt](url) → rien
//  - citations > x → x
//  - séparateurs ---, ***, ___ seuls sur une ligne → ligne vide
//  - espaces multiples → un seul espace (les sauts de ligne sont préservés)

const STYLES_UNICODE = /[\u{1D400}-\u{1D7FF}]/gu;
const LIGNE_PROTEGEE = /^(?:\$ |# ).*$/gm;
const MARQUE = /\uE000(\d+)\uE001/g;

/**
 * Remplace les lettres Unicode stylées (gras, italique, script, etc.) par les lettres normales.
 * Seul le bloc mathématique est touché : accents, emojis et autres symboles restent intacts.
 * @param {string} texte
 * @returns {string}
 */
export function lettresNormales(texte) {
  return String(texte).replace(STYLES_UNICODE, (c) => c.normalize('NFKC'));
}

/**
 * @param {string} texte
 * @returns {string}
 */
export function nettoyer(texte) {
  if (!texte) return '';
  const proteges = [];
  const texteProtege = lettresNormales(texte).replace(LIGNE_PROTEGEE, (ligne) => {
    proteges.push(ligne);
    return `\uE000${proteges.length - 1}\uE001`;
  });
  return texteProtege
    .replace(/^#{2,6}\s+/gm, '')
    .replace(/\*\*([^*\n]+)\*\*/g, '$1')
    .replace(/__([^_\n]+)__/g, '$1')
    .replace(/(?<!\*)\*([^*\n]+)\*(?!\*)/g, '$1')
    .replace(/(?<!_)_([^_\n]+)_(?!_)/g, '$1')
    .replace(/```[a-z]*\n?/gi, '')
    .replace(/`([^`\n]+)`/g, '$1')
    .replace(/!\[[^\]]*\]\([^)]+\)/g, '')
    .replace(/\[([^\]]+)\]\([^)]+\)/g, '$1')
    .replace(/^>\s?/gm, '')
    .replace(/^\s*[-*_]{3,}\s*$/gm, '')
    .replace(/[ \t]+/g, ' ')
    .replace(MARQUE, (_, i) => proteges[Number(i)]);
}

// Un asset de test doit rester sous la limite de lecture de DeviceChecks.
// Compter en UTF-8, y compris l'enveloppe JSON et les virgules inter-cas.
export const PLAFOND_FIXTURE = 4_000_000;
export const PLAFOND_ALIAS = 1_000_000;
export const lotirAliasAtlas = (cas, plafond = PLAFOND_ALIAS) => lotir(cas, 'cas', plafond, x => x.id);
export const lotirReconnaissanceAtlas = (fiches, plafond = PLAFOND_ALIAS) => lotir(fiches, 'fiches', plafond, x => x[1]);

function lotir(cas, champ, plafond, id) {
  const prefixe = `{"${champ}":[`, suffixe = ']}';
  const vide = prefixe.length + suffixe.length;
  const lots = [];
  let lignes = [], octets = vide;
  for (const temoin of cas) {
    const ligne = JSON.stringify(temoin), taille = Buffer.byteLength(ligne);
    if (taille + vide > plafond) throw Error(`Témoin Atlas trop volumineux : ${id(temoin)}`);
    if (octets + taille + Number(lignes.length !== 0) > plafond) {
      lots.push(prefixe + lignes.join(',') + suffixe);
      lignes = [];
      octets = vide;
    }
    octets += taille + Number(lignes.length !== 0);
    lignes.push(ligne);
  }
  if (lignes.length) lots.push(prefixe + lignes.join(',') + suffixe);
  return lots;
}

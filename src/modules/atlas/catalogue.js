// Catalogue Atlas complet : les planches originales + les collections générées.
// Une seule liste commune, lue par la PWA, le build Android et les tests.
// `lire(chemin)` reçoit un chemin relatif au dossier `src/modules/atlas/` et retourne le JSON,
// déjà parsé ou une chaîne à parser (le build Android lit des fichiers bruts).
export async function chargerCatalogue(lire) {
  const json = async (chemin) => {
    const valeur = await lire(chemin);
    return typeof valeur === 'string' ? JSON.parse(valeur) : valeur;
  };
  const [planches, { collections }] = await Promise.all([json('planches.json'), json('collections/index.json')]);
  const ajouts = await Promise.all(collections.map(nom => json(`collections/${nom}`)));
  return planches.concat(...ajouts);
}

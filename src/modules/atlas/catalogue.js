// Catalogue Atlas complet : les planches originales + les collections générées.
// Une seule liste commune, lue par la PWA, le build Android et les tests.
// `lire(chemin)` reçoit un chemin relatif au dossier `src/modules/atlas/` et retourne le JSON,
// déjà parsé ou une chaîne à parser (le build Android lit des fichiers bruts).
export async function chargerCatalogue(lire) {
  const parse = (valeur) => (typeof valeur === 'string' ? JSON.parse(valeur) : valeur);
  const planches = parse(await lire('planches.json'));
  const index = parse(await lire('collections/index.json'));
  const ensemble = [...planches];
  for (const nom of index.collections) ensemble.push(...parse(await lire(`collections/${nom}`)));
  return ensemble;
}

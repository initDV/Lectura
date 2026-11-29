#!/usr/bin/env node
// Adaptation Lectura, données Periodic-Table-JSON sous CC BY-SA 3.0. Voir THIRD_PARTY_LICENSES.md.
import { createHash } from 'node:crypto';
import { readFile } from 'node:fs/promises';
import { ecrireFiches, xml } from './atlas-data/ecriture.mjs';

const [source, sortie] = process.argv.slice(2);
if (!source || !sortie) throw Error('Usage : node tools/atlas-elements.mjs <PeriodicTableJSON.json> <elements.json>');
const entree = await readFile(source);
const sources = JSON.parse(await readFile(new URL('./atlas-data/sources.json', import.meta.url), 'utf8'));
if (createHash('sha256').update(entree).digest('hex') !== sources['chimie/PeriodicTableJSON.json'].sha256) {
  throw Error('Instantané Periodic-Table-JSON différent de la source épinglée.');
}

// Noms français officiels des 118 éléments (le JSON porte 119 entrées ; 119 est exclu).
const FRANCAIS = {
  Hydrogen: 'Hydrogène', Helium: 'Hélium', Lithium: 'Lithium', Beryllium: 'Béryllium', Boron: 'Bore',
  Carbon: 'Carbone', Nitrogen: 'Azote', Oxygen: 'Oxygène', Fluorine: 'Fluor', Neon: 'Néon',
  Sodium: 'Sodium', Magnesium: 'Magnésium', Aluminium: 'Aluminium', Silicon: 'Silicium', Phosphorus: 'Phosphore',
  Sulfur: 'Soufre', Chlorine: 'Chlore', Argon: 'Argon', Potassium: 'Potassium', Calcium: 'Calcium',
  Scandium: 'Scandium', Titanium: 'Titane', Vanadium: 'Vanadium', Chromium: 'Chrome', Manganese: 'Manganèse',
  Iron: 'Fer', Cobalt: 'Cobalt', Nickel: 'Nickel', Copper: 'Cuivre', Zinc: 'Zinc',
  Gallium: 'Gallium', Germanium: 'Germanium', Arsenic: 'Arsenic', Selenium: 'Sélénium', Bromine: 'Brome',
  Krypton: 'Krypton', Rubidium: 'Rubidium', Strontium: 'Strontium', Yttrium: 'Yttrium', Zirconium: 'Zirconium',
  Niobium: 'Niobium', Molybdenum: 'Molybdène', Technetium: 'Technétium', Ruthenium: 'Ruthénium', Rhodium: 'Rhodium',
  Palladium: 'Palladium', Silver: 'Argent', Cadmium: 'Cadmium', Indium: 'Indium', Tin: 'Étain',
  Antimony: 'Antimoine', Tellurium: 'Tellure', Iodine: 'Iode', Xenon: 'Xénon', Cesium: 'Césium',
  Barium: 'Baryum', Lanthanum: 'Lanthane', Cerium: 'Cérium', Praseodymium: 'Praséodyme', Neodymium: 'Néodyme',
  Promethium: 'Prométhium', Samarium: 'Samarium', Europium: 'Europium', Gadolinium: 'Gadolinium', Terbium: 'Terbium',
  Dysprosium: 'Dysprosium', Holmium: 'Holmium', Erbium: 'Erbium', Thulium: 'Thulium', Ytterbium: 'Ytterbium',
  Lutetium: 'Lutécium', Hafnium: 'Hafnium', Tantalum: 'Tantale', Tungsten: 'Tungstène', Rhenium: 'Rhénium',
  Osmium: 'Osmium', Iridium: 'Iridium', Platinum: 'Platine', Gold: 'Or', Mercury: 'Mercure',
  Thallium: 'Thallium', Lead: 'Plomb', Bismuth: 'Bismuth', Polonium: 'Polonium', Astatine: 'Astate',
  Radon: 'Radon', Francium: 'Francium', Radium: 'Radium', Actinium: 'Actinium', Thorium: 'Thorium',
  Protactinium: 'Protactinium', Uranium: 'Uranium', Neptunium: 'Neptunium', Plutonium: 'Plutonium', Americium: 'Américium',
  Curium: 'Curium', Berkelium: 'Berkelium', Californium: 'Californium', Einsteinium: 'Einsteinium', Fermium: 'Fermium',
  Mendelevium: 'Mendélévium', Nobelium: 'Nobelium', Lawrencium: 'Lawrencium', Rutherfordium: 'Rutherfordium',
  Dubnium: 'Dubnium', Seaborgium: 'Seaborgium', Bohrium: 'Bohrium', Hassium: 'Hassium', Meitnerium: 'Meitnerium',
  Darmstadtium: 'Darmstadtium', Roentgenium: 'Roentgenium', Copernicium: 'Copernicium', Nihonium: 'Nihonium',
  Flerovium: 'Flerovium', Moscovium: 'Moscovium', Livermorium: 'Livermorium', Tennessine: 'Tennesse', Oganesson: 'Oganesson',
};


const ink = '#edf7ff', soft = '#b5cbe3', mint = '#8bf2d5', gold = '#ffda9d';
const rect = (x, y, w, h, fill, r = 0) => `<rect x="${x}" y="${y}" width="${w}" height="${h}" rx="${r}" fill="${fill}"/>`;
const text = (x, y, size, value, color = ink, weight = 600) =>
  `<text x="${x}" y="${y}" font-family="sans-serif" font-size="${size}" font-weight="${weight}" fill="${color}">${xml(value)}</text>`;
const de = s => /^[aàâeéèêiîoôuûyh]/iu.test(s) ? `d’${s.toLowerCase()}` : `de ${s.toLowerCase()}`;

function fiche({ number: z, name, symbol, shells, period }) {
  const nom = FRANCAIS[name];
  if (!nom || !/^[A-Z][a-z]?$/.test(symbol) || !Number.isInteger(period) || period < 1 || period > 7 ||
      shells.some(n => !Number.isInteger(n) || n < 1 || n > 32) || shells.length > 7 || shells.reduce((a, b) => a + b, 0) !== z) {
    throw Error(`Données d’élément incohérentes : ${z} ${name}`);
  }
  const modele = z >= 103;
  const diagramme = shells.map((n, i) => {
    const y = 92 + 16 * i;
    // Chacune des barres est proportionnelle au nombre d’électrons dans cette couche.
    return text(35, y + 4, 10, `${i + 1}`, soft) + rect(54, y - 4, 176, 8, '#213a55', 2) +
      rect(54, y - 4, n * 5.5, 8, i === shells.length - 1 ? gold : mint, 2) + text(239, y + 4, 11, n);
  }).join('');
  const svg = `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 420 248"><g>` +
    rect(9, 9, 402, 230, '#101e31', 14) + rect(24, 59, 244, 148, '#11263d', 8) + rect(280, 59, 116, 148, '#11263d', 8) +
    text(24, 25, 11, modele ? 'ÉLÉMENTS / RÉPARTITION MODÉLISÉE' : 'ÉLÉMENTS / ATOME NEUTRE', mint) + text(24, 47, 22, nom) +
    text(35, 75, 10, 'COUCHES ÉLECTRONIQUES', soft) + `<g id="diagramme">${diagramme}</g>` +
    text(292, 107, 37, symbol, mint, 700) + text(292, 131, 14, `Z = ${z}`) + text(292, 153, 12, `Période ${period}`, soft) +
    text(292, 181, 12, `${z} ${z === 1 ? 'proton' : 'protons'}`, soft) +
    text(24, 226, 11, 'Couches : Periodic-Table-JSON · CC BY-SA 3.0', soft) + '</g></svg>';
  const expressions = [`élément ${nom}`, `élément chimique ${nom}`, `atome ${de(nom)}`, `élément numéro ${z}`,
    `numéro atomique ${z}`, `${name} atom`, `element ${name}`, `atomic number ${z}`];
  if (symbol === 'Ts') expressions.push('élément Tennessine');
  if (symbol === 'Al') expressions.push('aluminum atom');
  if (symbol === 'Cs') expressions.push('caesium atom');
  const scenario = [
    { mots: 'couches électroniques|shell populations|electron shells', zone: [26, 61, 240, 143],
      suite: 'répartition des électrons|répartition par couche|electron shell populations', trajet: null },
    { mots: 'numéro atomique|atomic number|protons', zone: [283, 113, 109, 78],
      suite: 'nombre de protons|numéro de l’élément|proton count', trajet: null },
  ];
  const description = `${nom} (${symbol}), numéro atomique ${z}, période ${period}. Dans l’atome neutre, les électrons ` +
    `se répartissent par couche : ${shells.join(', ')}. ` +
    (modele ? 'Répartition issue du modèle de référence, pas une mesure directe des couches.' : 'Les barres représentent des effectifs, pas des orbites.');
  return { id: `element-${symbol.toLowerCase()}`, nom, description, expressions, rappels: [], scenario, svg };
}

const liste = JSON.parse(entree).elements.filter(e => e.number >= 1 && e.number <= 118).sort((a, b) => a.number - b.number);
if (!liste.every((e, i) => e.number === i + 1)) throw Error('Les numéros atomiques 1–118 doivent être présents une seule fois.');
await ecrireFiches(sortie, liste.map(fiche), 118);

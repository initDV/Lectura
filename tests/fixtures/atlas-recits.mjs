import { readFile } from 'node:fs/promises';

export const recitsAttendus = ['honte', 'tendresse', 'peur', 'nostalgie', 'soulagement'].map(id => `recit-${id}`);
export const projectionsTrainMinuit = ['recit-honte', 'recit-tendresse', 'recit-peur', 'recit-nostalgie'];
// Texte intégral du retour Android, avec ses dialogues et marques de gras.
export const lireRecit = () => readFile(new URL('./train-minuit.txt', import.meta.url), 'utf8');
export const casRecits = [
  ['Puis vint la **honte**.', 'recit-honte'],
  ['L’homme sourit avec une **tendresse** inattendue.', 'recit-tendresse'],
  ['J’avais **peur**.', 'recit-peur'],
  ['Aujourd’hui, je regarde en arrière et je ressens surtout de la **nostalgie**…', 'recit-nostalgie'],
  ['Elle soupira de **soulagement** en retrouvant le quai.', 'recit-soulagement'],
  ['**Le dernier train de minuit**'],
  ['Liste : j’avais **peur**.'],
  ['Liste des émotions : inquiétude, peur, tendresse, honte, nostalgie, soulagement.'],
  ['Peur. **Honte**. Tendresse.'],
  ['On cite « j’avais **peur** ».'],
  ['Elle cite `je ressens surtout de la **nostalgie**`.'],
  ['Je n’avais pas peur.'],
  ['J’avais peur ?'],
  ['Vint la, **honte**.'],
  ['Vint la **honte.'],
  ['Elle avait **peur** devant le prisme optique.'],
  ['# Elle avait peur.'],
  ['$ Elle avait peur.'],
];

import { describe, it, expect } from 'vitest';
import { nettoyer, lettresNormales } from '../src/modules/text-clean.js';
import { motEnPhonemes, phonemiser, COMMANDES_EPELEES } from '../src/modules/voice/g2p_fr.js';

// Lettres stylées écrites hors du BMP, comme les copier-coller de Facebook.
const gras = (s) => [...s].map((c) => {
  const i = 'ABCDEFGHIJKLMNOPQRSTUVWXYZ'.indexOf(c), j = 'abcdefghijklmnopqrstuvwxyz'.indexOf(c);
  const k = '0123456789'.indexOf(c);
  if (i >= 0) return String.fromCodePoint(0x1D400 + i);
  if (j >= 0) return String.fromCodePoint(0x1D41A + j);
  if (k >= 0) return String.fromCodePoint(0x1D7CE + k);
  return c;
}).join('');
const italique = (s) => [...s].map((c) => {
  const j = 'abcdefghijklmnopqrstuvwxyz'.indexOf(c);
  return j >= 0 ? String.fromCodePoint(0x1D44E + j) : c;
}).join('');

describe('texte collé : lettres Unicode stylées', () => {
  it('convertit le gras en lettres normales', () => {
    expect(nettoyer(gras('Bonjour'))).toBe('Bonjour');
    expect(nettoyer(gras('Rendez-vous 2026'))).toBe('Rendez-vous 2026');
  });
  it('convertit l’italique en lettres normales', () => {
    expect(nettoyer(italique('italique'))).toBe('italique');
  });
  it('garde les accents et la casse', () => {
    expect(nettoyer(gras('Élève évaluée à Genève'))).toBe('Élève évaluée à Genève');
  });
  it('laisse les emojis intacts', () => {
    expect(nettoyer(`${gras('Succès')} 🎉 🚀 👍🏽`)).toBe('Succès 🎉 🚀 👍🏽');
  });
  it('garde guillemets, puces et apostrophes', () => {
    const texte = '« Bonjour » dit-il.\n• premier point\n• second point\nL’aube ‘ok’ “oui” ‘non’';
    expect(nettoyer(texte)).toBe(texte);
    expect(nettoyer(gras('« Bonjour » ') + '•')).toBe('« Bonjour » •');
  });
  it('convertit sans toucher le reste du texte', () => {
    expect(lettresNormales(gras('ab') + ' ligne ' + gras('cd'))).toBe('ab ligne cd');
  });
});

describe('texte collé : Markdown et commandes', () => {
  it('retire toujours le Markdown dans la prose', () => {
    expect(nettoyer('Un **mot** et *deux* et `trois`.')).toBe('Un mot et deux et trois.');
    expect(nettoyer('## Titre\n[lien](https://x.y)')).toBe('Titre\nlien');
  });
  it('affiche la commande entière, même avec * et _', () => {
    expect(nettoyer('$ ls *.txt my_file_name')).toBe('$ ls *.txt my_file_name');
    expect(nettoyer('$ lscpu --extended=CPU,MAXMHZ')).toBe('$ lscpu --extended=CPU,MAXMHZ');
  });
  it('garde les espaces d’une commande', () => {
    expect(nettoyer('$ grep  -r  "x"  .')).toBe('$ grep  -r  "x"  .');
  });
  it('garde un commentaire tel quel et nettoie le texte voisin', () => {
    expect(nettoyer('# *note* _brute_\nUn **mot**')).toBe('# *note* _brute_\nUn mot');
  });
  it('convertit les lettres stylées dans une commande sans la tronquer', () => {
    expect(nettoyer('$ ' + gras('lscpu'))).toBe('$ lscpu');
  });
});

describe('texte collé : noms de commandes épelés', () => {
  it('épelle lscpu lettre par lettre', () => {
    expect(motEnPhonemes('lscpu').replace(/[ˈ-]/g, '').split(' ')).toEqual(['ɛl', 'ɛs', 'se', 'pe', 'y']);
  });
  it('épelle les commandes de la liste, et seulement elles', () => {
    for (const c of COMMANDES_EPELEES) expect(motEnPhonemes(c).split(' ').length).toBe(c.length);
    expect(motEnPhonemes('bonjour')).not.toContain(' ');
  });
  it('épelle une commande dans une phrase', () => {
    expect(phonemiser('Tapez lscpu.')).toContain('ɛl ˈɛs');
  });
});

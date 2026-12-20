// Échange de fichiers .lectura : les exemples écrits par le PC, Android et le Web se lisent dans les trois sens.
// Les trois fichiers sont des exemples du format v1 (pas des sorties d'appareils) : voir docs/DECISIONS-PC.md, D27.
import { describe, it, expect } from 'vitest';
import { readFileSync } from 'node:fs';
import { parseProject, serializeProject } from '../src/modules/project.js';

const lire = (nom) => readFileSync(new URL(`./fixtures/lectura/${nom}`, import.meta.url), 'utf8');

describe('échange .lectura PC, Android et Web', () => {
  it('lit les trois exemples sans erreur', () => {
    for (const nom of ['exemple-pc.lectura', 'exemple-android.lectura', 'exemple-web.lectura']) {
      expect(() => parseProject(lire(nom)), nom).not.toThrow();
    }
  });

  it('garde le contenu d’un fichier écrit par le PC : texte, sous-titres, personnage, thème, audio', () => {
    const p = parseProject(lire('exemple-pc.lectura'));
    expect(p.titre).toBe('Exemple PC');
    expect(p.texte).toContain('# Exemple de terminal');
    expect(p.timing).toBe('sous-titres');
    expect(p.segments).toHaveLength(2);
    expect(p.segments[1]).toMatchObject({ texte: 'Marche vers moi.', debutMs: 1000, finMs: 2600, expression: 'enthousiaste' });
    expect(p.personnageId).toBe('robot_rouge');
    expect(p.terminal.theme).toBe('matrix');
    expect(p.audio.source).toBe('fichier');
    expect(p.audio.nomFichier).toBe('voix.wav');
  });

  it('garde le contenu d’un fichier écrit par Android : fond, mouvements, thème du terminal', () => {
    const p = parseProject(lire('exemple-android.lectura'));
    expect(p.segments).toHaveLength(1);
    expect(p.terminal.theme).toBe('ambre');
    expect(p.reglages).toMatchObject({ mouvements: 'calme', emotions: false, fond: '#101820' });
    expect(p.personnageId).toBe('robot_lectura');
  });

  it('un aller-retour Web est stable pour chaque exemple', () => {
    for (const nom of ['exemple-pc.lectura', 'exemple-android.lectura', 'exemple-web.lectura']) {
      const once = parseProject(lire(nom));
      expect(parseProject(serializeProject(once)), nom).toEqual(once);
    }
  });

  it('le Web ne garde que ses propres champs : decor et camera du PC ne passent pas par lui', () => {
    // Limite connue et voulue : le Web ignore les clés inconnues (normalizeProject). Le PC, lui, les conserve.
    const p = parseProject(lire('exemple-pc.lectura'));
    expect(p).not.toHaveProperty('decor');
    expect(p).not.toHaveProperty('camera');
  });
});

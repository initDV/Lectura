// Les catégories du tiroir ont des écrans séparés. Aucun réglage du plateau ici.
import { store } from '../state.js';
import { h, add, clear, field, debounce } from './dom.js';
import { t, taille, LANGUES } from '../modules/i18n.js';
import { majReglages } from '../app.js';
import { THEMES, POLICES } from '../modules/themes.js';
import { storageInfo, requestPersist } from '../modules/pwa.js';
import { report, notify } from '../modules/errors.js';
import { VERSION, BUILD } from '../version.js';

export async function render(root) {
  const cible = new URLSearchParams(location.hash.split('?')[1]).get('section');
  const s = store.settings;
  const sauver = patch => majReglages(patch).catch(err => report('reglages', err));
  const sauverDoux = debounce(sauver, 300);
  const card = (cle, ...kids) => h('section', { class: 'card' }, h('h2', { text: t(cle) }), ...kids);
  const coche = (cle, texte) => h('label', { class: 'check' }, h('input', { type: 'checkbox', checked: !!s[cle], onChange: e => sauver({ [cle]: e.target.checked }) }), t(texte));
  if (cible === 'application') {
    const langue = h('select', null, ...Object.entries(LANGUES).map(([c, n]) => h('option', { value: c, text: n })));
    langue.value = s.langue;
    langue.addEventListener('change', () => sauver({ langue: langue.value }));
    const themes = ['actuel', 'eminence-clair', 'eminence-sombre', 'pastel', 'papier', 'minimaliste', 'ocean', 'foret', 'retro', 'safran'];
    const theme = h('select', { id: 'theme-app', onChange: e => { document.documentElement.dataset.theme = e.target.value; sauver({ themeApp: e.target.value }); } },
      ...themes.map(v => h('option', { value: v, selected: s.themeApp === v, text: v.replaceAll('-', ' ') })));
    add(root, h('h1', { text: t('scene.application') }), card('reglages.langue', field(t('reglages.langue.choix'), langue)),
      card('reglages.themeApp', field(t('reglages.themeApp'), theme), coche('reduireAnimations', 'reglages.reduire')));
    return;
  }
  if (cible === 'avance') {
    const { motsPersoPanel } = await import('./mots-perso.js');
    const terminal = (cleReglage, cleProjet, v) => {
      if (store.projet) { store.projet.terminal[cleProjet] = v; store.modifie = true; }
      sauverDoux({ [cleReglage]: v });
    };
    const theme = h('select', null, ...Object.entries(THEMES).map(([c, d]) => h('option', { value: c, text: d.nom })));
    theme.value = THEMES[s.themeTerminal] ? s.themeTerminal : 'sombre';
    theme.addEventListener('change', () => terminal('themeTerminal', 'theme', theme.value));
    const police = h('select', null, ...Object.keys(POLICES).map(p => h('option', { value: p, text: p })));
    police.value = POLICES[s.policeTerminal] ? s.policeTerminal : 'JetBrains Mono';
    police.addEventListener('change', () => terminal('policeTerminal', 'police', police.value));
    const titreTerm = h('input', { type: 'text', value: s.titreTerminal, maxLength: 60, autocomplete: 'off', onInput: e => sauverDoux({ titreTerminal: e.target.value }) });
    const curseur = (cle, projet, label, min, max) => {
      const champ = h('input', { type: 'range', min, max, step: 1, value: s[cle], onInput: e => { e.target.setAttribute('aria-valuetext', e.target.value); terminal(cle, projet, +e.target.value); } });
      return field(t(label), champ);
    };
    const stock = h('dl', { class: 'kv' }), jauge = h('progress', { max: 1, value: 0, 'aria-label': t('reglages.stockage') });
    async function majStockage() {
      const i = await storageInfo(); jauge.value = i.ratio || 0;
      clear(stock).append(h('dt', { text: t('reglages.stockage.utilise') }), h('dd', { text: Number.isFinite(i.usage) ? `${taille(i.usage)} / ${taille(i.quota)}` : t('reglages.stockage.inconnu') }),
        h('dt', { text: t('reglages.stockage.persistant') }), h('dd', { text: t(i.persiste ? 'commun.oui' : 'commun.non') }));
    }
    const proteger = h('button', { type: 'button', class: 'btn', text: t('reglages.stockage.proteger'), onClick: async () => {
      notify(t((await requestPersist()) ? 'reglages.stockage.protegeOk' : 'reglages.stockage.protegeNon'), 'info'); majStockage();
    } });
    const liberer = h('button', { type: 'button', class: 'btn btn-danger', text: t('reglages.stockage.liberer'), onClick: async () => {
      if (!confirm(t('reglages.stockage.confirmer'))) return;
      try { const { getEngine } = await import('../modules/voice/engine.js'); await (await getEngine('piper')).removeAll(); notify(t('reglages.stockage.libere'), 'ok'); }
      catch (err) { report('stockage', err); }
      majStockage();
    } });
    const couleurs = { mur: '#1a2340', sol: '#1c1429', horizon: '#00d4ff', neon: '#ff3ea5' };
    const champs = Object.entries(couleurs).map(([cle, valeur]) => {
      const couleur = h('input', { type: 'color', value: s.decor?.[cle] || valeur,
        onChange: e => sauver({ decor: { ...s.decor, [cle]: e.target.value } }) });
      return [cle, couleur];
    });
    const resetDecor = () => { for (const [cle, input] of champs) input.value = couleurs[cle]; sauver({ decor: { ...couleurs } }); };
    add(root, h('h1', { text: t('scene.avance') }), card('reglages.terminal', field(t('reglages.titreTerminal'), titreTerm),
      h('div', { class: 'grid-2' }, field(t('reglages.theme'), theme), field(t('reglages.police'), police),
        curseur('tailleTexte', 'taille', 'reglages.taille', 12, 40), curseur('vitesseDefilement', 'vitesseCps', 'reglages.vitesse', 5, 120)),
      coche('modePresentation', 'reglages.presentation')),
      card('reglages.decor', h('div', { class: 'grid-2' }, ...champs.map(([cle, input]) => field(t(`reglages.decor.${cle}`), input))),
        h('p', { class: 'muted small', text: t('reglages.decor.aide') }), h('button', { class: 'btn', type: 'button', onClick: resetDecor, text: t('reglages.decor.reset') })),
      card('reglages.mots', motsPersoPanel({ sauver }).el), card('reglages.stockage', jauge, stock, h('div', { class: 'row' }, proteger, liberer)),
      card('reglages.version', h('p', { text: `Lectura ${VERSION} (${BUILD})` })));
    majStockage();
    return;
  }
  const [{ voicePanel }, { voixHdPanel }] = await Promise.all([import('./voix-panel.js'), import('./voix-hd.js')]);
  const voix = { moteur: s.moteurVoix, id: s.voixId, vitesse: s.vitesseVoix, hauteur: s.hauteurVoix };
  const panneau = voicePanel({ voix, volume: s.volume, onChange: v => {
    if (store.projet) { Object.assign(store.projet.audio.voix, v); store.modifie = true; }
    sauverDoux({ moteurVoix: v.moteur, voixId: v.id, vitesseVoix: v.vitesse, hauteurVoix: v.hauteur });
  }, onVolume: v => sauverDoux({ volume: v }) });
  const hd = voixHdPanel({ onChange: () => panneau.refresh() });
  add(root, h('h1', { text: t('scene.voixSection') }), card('reglages.voix', panneau.el), card('voix.hd.titre', hd.el));
  return () => { panneau.stop(); hd.stop(); };
}

import { h } from './dom.js';
import { t } from '../modules/i18n.js';
import { logError } from '../modules/errors.js';

export function atlasHorsLigne() {
  let requete = null;
  const etat = h('p', { class: 'small muted', role: 'status', text: t('atlas.horsLigne.aide') });
  const avance = h('progress', { max: 1, value: 0, hidden: true, 'aria-label': t('atlas.horsLigne.titre') });
  const bouton = h('button', { type: 'button', class: 'btn', text: t('atlas.horsLigne.titre'), onClick: async () => {
    if (requete) { requete.abort(); return; }
    const a = new AbortController(); requete = a;
    avance.hidden = false; avance.value = 0; bouton.textContent = t('commun.annuler');
    try {
      const { installerAtlas } = await import('../modules/atlas/embarque.js');
      await installerAtlas(a.signal, (n, total) => { avance.value = n / total; });
      etat.textContent = t('atlas.horsLigne.pret');
    } catch (err) {
      etat.textContent = t(a.signal.aborted ? 'atlas.horsLigne.pause' : 'atlas.horsLigne.echec');
      if (!a.signal.aborted) logError('atlas-hors-ligne', err);
      a.abort();
    } finally { requete = null; avance.hidden = true; bouton.textContent = t('atlas.horsLigne.titre'); }
  } });
  return { el: h('div', { class: 'stack' }, bouton, etat, avance), stop: () => requete?.abort() };
}

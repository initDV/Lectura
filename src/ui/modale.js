// Dialogues : clic extérieur, Échap, focus enfermé puis rendu, et poignée des tiroirs.
import { h } from './dom.js';
import { icon } from './icons.js';
import { t } from '../modules/i18n.js';

export function ouvrirModale(titre, contenu, nettoyer, { bas = false } = {}) {
  const avant = document.activeElement;
  const app = document.getElementById('app'), haut = document.querySelector('.topbar');
  const fondInerte = !document.fullscreenElement ? [app, haut].filter(el => el && !el.inert) : [];
  let fermee = false;
  const fermer = () => {
    if (fermee) return;
    fermee = true;
    fond.remove(); document.removeEventListener('keydown', clavier, true);
    for (const el of fondInerte) el.inert = false;
    if (avant?.isConnected) avant.focus?.({ preventScroll: true });
    nettoyer?.();
  };
  const clavier = e => {
    if ([...fond.parentElement.querySelectorAll(':scope > .modal-backdrop')].at(-1) !== fond) return;
    if (e.key === 'Escape') { e.preventDefault(); e.stopImmediatePropagation(); fermer(); }
    if (e.key !== 'Tab') return;
    const possibles = [...feuille.querySelectorAll('button:not(:disabled), a[href], input:not(:disabled), select:not(:disabled), textarea:not(:disabled), summary, [tabindex="0"]')]
      .filter(el => el.getClientRects().length);
    const cible = e.shiftKey ? possibles.at(-1) : possibles[0];
    const bord = e.shiftKey ? possibles[0] : possibles.at(-1);
    if (document.activeElement === bord || !feuille.contains(document.activeElement)) { e.preventDefault(); cible?.focus(); }
  };
  const croix = h('button', { type: 'button', class: 'btn-discret', 'aria-label': t('commun.fermer'), onClick: fermer }, icon('x'));
  const poignee = bas ? h('div', { class: 'poignee-tiroir', 'aria-hidden': 'true' }) : null;
  const entete = h('h2', null, titre, croix);
  const feuille = h('div', { class: `feuille${bas ? ' feuille-basse' : ''}`, role: 'dialog', 'aria-modal': 'true', 'aria-label': titre }, poignee, entete, ...contenu(fermer));
  const fond = h('div', { class: `modal-backdrop${bas ? ' fond-tiroir' : ''}` }, feuille);
  if (bas) {
    let depart;
    for (const zone of [poignee, entete]) {
      zone.addEventListener('pointerdown', e => {
        if (!e.isPrimary || e.button !== 0 || e.target.closest('button')) return;
        depart = [e.pointerId, e.clientY]; zone.setPointerCapture(e.pointerId);
      });
      const reposer = () => { depart = null; feuille.style.transform = ''; };
      zone.addEventListener('pointermove', e => {
        if (e.pointerId === depart?.[0]) feuille.style.transform = `translateY(${Math.max(0, e.clientY - depart[1])}px)`;
      });
      zone.addEventListener('pointerup', e => { if (e.pointerId === depart?.[0] && e.clientY - depart[1] >= 60) fermer(); reposer(); });
      zone.addEventListener('pointercancel', reposer);
    }
  }
  fond.addEventListener('click', e => { if (e.target === fond) fermer(); });
  document.addEventListener('keydown', clavier, true);
  (document.fullscreenElement || document.body).append(fond);
  for (const el of fondInerte) el.inert = true;
  croix.focus({ preventScroll: true });
  return { fermer, feuille };
}

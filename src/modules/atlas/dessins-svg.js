// Parcours à la demande des planches SVG groupées de l’Atlas/Holo.
import { h, field } from '../../ui/dom.js';
import { logError } from '../errors.js';
import { t } from '../i18n.js';
import { INDEX_ATLAS } from './embarque.js';
import { chargerCatalogueSvg, lireIndexCataloguesSvg, svgDessinCatalogue } from './catalogue-svg.js';
import { plierRecherche } from './format.js';

const PAR_PAGE = 12;
const DOSSIER = new URL('./catalogues-svg/', import.meta.url);

export async function installerCataloguesSvg(signal, progression = () => {}) {
  if (!INDEX_ATLAS || !navigator.serviceWorker?.controller || !globalThis.caches) throw Error('Atlas SVG : stockage hors ligne indisponible.');
  const { catalogues } = await lireIndexCataloguesSvg();
  let recus = 0;
  progression(recus, catalogues.length);
  for (let i = 0; i < catalogues.length; i += 4) {
    signal.throwIfAborted();
    const resultats = await Promise.allSettled(catalogues.slice(i, i + 4).map(async (entree) => {
      const url = new URL(entree.fichier, DOSSIER).href;
      if (!await caches.match(url)) {
        const res = await fetch(url, { signal });
        if (!res.ok) throw Error(`Atlas SVG : ${res.status} (${entree.fichier}).`);
        await res.arrayBuffer();
        if (!await caches.match(url)) throw Error('Atlas SVG : le catalogue reçu n’a pas été conservé hors ligne.');
      }
      signal.throwIfAborted();
      progression(++recus, catalogues.length);
    }));
    const echec = resultats.find((r) => r.status === 'rejected');
    if (echec) throw echec.reason;
  }
}

export async function remplirCataloguesSvg(cadre) {
  let index;
  try { index = await lireIndexCataloguesSvg(); }
  catch (err) { cadre.textContent = t('atlas.dessinsSvg.echec'); throw err; }

  const choix = h('select', { 'aria-label': t('atlas.dessinsSvg.catalogue') }, ...index.catalogues.map((c) => h('option', {
    value: String(c.numero), text: `Catalogue ${String(c.numero).padStart(3, '0')} · ${c.familles.join(' · ')} · ${String(c.debut).padStart(5, '0')}–${String(c.fin).padStart(5, '0')}`,
  })));
  const recherche = h('input', { type: 'search', maxLength: 120, autocomplete: 'off', placeholder: t('atlas.dessinsSvg.recherche') });
  const statut = h('p', { class: 'small muted', role: 'status' });
  const resultats = h('div', { dataset: { atlasSvg: 'resultats' } });
  const precedent = h('button', { type: 'button', class: 'btn btn-ghost', text: t('atlas.dessinsSvg.precedent'), disabled: true });
  const suivant = h('button', { type: 'button', class: 'btn btn-ghost', text: t('atlas.dessinsSvg.suivant'), disabled: true });
  const pageInfo = h('span', { class: 'small muted', role: 'status' });
  const reessayer = h('button', { type: 'button', class: 'btn btn-ghost', text: t('atlas.dessinsSvg.reessayer'), hidden: true,
    onClick: () => choisir(choix.value) });
  let catalogue = null, page = 0, rechercheTimer = 0, chargement = null;

  function afficher() {
    if (!catalogue) return;
    const mots = plierRecherche(recherche.value);
    const trouves = catalogue.dessins.filter((d) => !mots || d.recherche.includes(mots));
    const debut = page * PAR_PAGE, elements = trouves.slice(debut, debut + PAR_PAGE);
    statut.textContent = trouves.length
      ? t('atlas.dessinsSvg.nombre', { total: trouves.length, numero: catalogue.entree.numero })
      : t('atlas.dessinsSvg.vide');
    pageInfo.textContent = trouves.length ? `${debut + 1}–${Math.min(debut + PAR_PAGE, trouves.length)} / ${trouves.length}` : '';
    precedent.disabled = page === 0;
    suivant.disabled = debut + PAR_PAGE >= trouves.length;
    resultats.replaceChildren(...elements.map((dessin) => h('article', { class: 'card atlas-svg-item' },
      h('h3', { text: dessin.titre }),
      h('img', { src: `data:image/svg+xml;charset=utf-8,${encodeURIComponent(svgDessinCatalogue(dessin, catalogue, 'vignette'))}`,
        alt: dessin.titre, width: 220, height: 180, loading: 'lazy' }),
      h('p', { class: 'small muted', text: dessin.description }),
      h('code', { class: 'atlas-svg-id', text: dessin.id }))));
  }
  async function choisir(numero) {
    chargement?.abort();
    chargement = new AbortController();
    const controle = chargement;
    catalogue = null; page = 0; resultats.replaceChildren(); reessayer.hidden = true;
    statut.textContent = t('atlas.dessinsSvg.chargement');
    precedent.disabled = true; suivant.disabled = true; pageInfo.textContent = '';
    try {
      catalogue = await chargerCatalogueSvg(index.catalogues.find((c) => c.numero === Number(numero)), controle.signal);
      if (chargement !== controle) return;
      afficher();
    } catch (err) {
      if (controle.signal.aborted) return;
      logError('atlas-svg', err);
      statut.textContent = t('atlas.dessinsSvg.echec'); reessayer.hidden = false;
    }
  }
  choix.addEventListener('change', () => choisir(choix.value));
  recherche.addEventListener('input', () => {
    clearTimeout(rechercheTimer);
    rechercheTimer = setTimeout(() => { page = 0; afficher(); }, 120);
  });
  precedent.addEventListener('click', () => { page--; afficher(); });
  suivant.addEventListener('click', () => { page++; afficher(); });

  let installation = null;
  const stockageSvgDisponible = () => Boolean(INDEX_ATLAS && navigator.serviceWorker?.controller && globalThis.caches);
  const progression = h('progress', { max: 1, value: 0, hidden: true, 'aria-label': t('atlas.dessinsSvg.telecharger') });
  const etatInstallation = h('p', { class: 'small muted', role: 'status' });
  const installer = h('button', { type: 'button', class: 'btn btn-ghost', text: t('atlas.dessinsSvg.telecharger'),
    disabled: !stockageSvgDisponible(),
    onClick: async () => {
      if (installation) { installation.abort(); return; }
      const controle = new AbortController(); installation = controle;
      progression.hidden = false; progression.value = 0; installer.textContent = t('commun.annuler');
      try {
        await installerCataloguesSvg(controle.signal, (n, total) => { progression.value = n / total; });
        etatInstallation.textContent = t('atlas.dessinsSvg.telechargementPret');
      } catch (err) {
        etatInstallation.textContent = t(controle.signal.aborted ? 'atlas.dessinsSvg.telechargementPause' : 'atlas.dessinsSvg.telechargementEchec');
        if (!controle.signal.aborted) logError('atlas-svg-hors-ligne', err);
      } finally {
        installation = null; progression.hidden = true; installer.textContent = t('atlas.dessinsSvg.telecharger');
      }
    },
  });
  navigator.serviceWorker?.addEventListener('controllerchange', () => { installer.disabled = !stockageSvgDisponible(); });

  cadre.replaceChildren(
    h('p', { class: 'small muted', text: t('atlas.dessinsSvg.aide', { total: index.total, fichiers: index.catalogues.length }) }),
    field(t('atlas.dessinsSvg.catalogue'), choix),
    field(t('atlas.dessinsSvg.recherche'), recherche),
    h('div', { class: 'row' }, precedent, pageInfo, suivant),
    h('div', { class: 'row' }, statut, reessayer), resultats,
    h('div', { class: 'stack' }, installer, etatInstallation, progression),
  );
  await choisir(choix.value);
}

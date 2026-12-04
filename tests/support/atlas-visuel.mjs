// Partagé par la revue Chromium et l’audit de la sélection éditoriale.
// La mesure SVG s’exécute dans la page ; la comparaison ne dépend pas du DOM.
export async function mesurerFormes(fiches) {
    const zone = document.querySelector('main');
    const parser = new DOMParser(), cache = document.createElement('canvas'), w = cache.width = 112, h = cache.height = 48;
    const ctx = cache.getContext('2d', { willReadFrequently: true });
    const silhouettes = [], defauts = [];
    for (const { id, svg, testerCadre } of fiches) {
      const nouveau = id.startsWith('atelier-');
      const xml = parser.parseFromString(svg, 'image/svg+xml');
      if (xml.documentElement.localName !== 'svg' || xml.querySelector('parsererror')) throw Error(`XML ${id}`);
      const root = xml.documentElement;
      if (nouveau) {
        zone.replaceChildren(root.cloneNode(true));
        const dessin = zone.firstElementChild;
        dessin.setAttribute('width', '320');
        dessin.setAttribute('height', '189');
        const cadre = dessin.querySelector('g#diagramme').getBBox();
        if (testerCadre && (cadre.x < 15 || cadre.y < 57 || cadre.x+cadre.width > 405 || cadre.y+cadre.height > 206)) {
          defauts.push({ id, debordement: [cadre.x, cadre.y, cadre.width, cadre.height] });
        }
        const contenu = [...dessin.querySelectorAll('text')].map((el) => {
          const { x, y, width, height } = el.getBBox();
          return { texte: el.textContent, x, y, x2: x + width, y2: y + height };
        });
        for (const { texte, x, x2, y, y2 } of contenu) {
          if (x < 12 || x2 > 408 || y < 11 || y2 > 238) defauts.push({ id, texte, x, x2, y, y2 });
        }
        for (const [i, a] of contenu.entries()) for (const b of contenu.slice(i + 1)) {
          const x = Math.min(a.x2, b.x2) - Math.max(a.x, b.x);
          const y = Math.min(a.y2, b.y2) - Math.max(a.y, b.y);
          if (x > 3 && y > 3 && x * y > 45) defauts.push({ id, chevauchement: [a.texte, b.texte] });
        }
      }
      // Compare la silhouette du sujet sans le titre, la légende ni la palette.
      // Pour les SVG sans groupe « diagramme », isole la fenêtre centrale et retire les cadres pleins.
      const diagramme = root.querySelector('g#diagramme');
      if (diagramme) root.replaceChildren(...root.querySelectorAll('defs'), diagramme);
      else for (const rect of root.querySelectorAll('rect')) {
        if (Number(rect.getAttribute('width')) >= 395 && Number(rect.getAttribute('height')) >= 220) rect.remove();
      }
      for (const el of root.querySelectorAll('text,title,desc')) el.remove();
      for (const el of root.querySelectorAll('rect,circle,ellipse,path,line,polyline,polygon')) {
        if (el.getAttribute('fill') === 'none' && el.getAttribute('stroke') === 'none') continue;
        el.setAttribute('fill', 'none');
        el.setAttribute('stroke', '#ffffff');
        el.setAttribute('stroke-width', '2.5');
      }
      root.setAttribute('viewBox', '18 58 384 147');
      root.setAttribute('preserveAspectRatio', 'none');
      root.setAttribute('width', `${w}`);
      root.setAttribute('height', `${h}`);
      const url = URL.createObjectURL(new Blob([new XMLSerializer().serializeToString(root)], { type: 'image/svg+xml' }));
      try {
        const img = new Image();
        img.src = url;
        await img.decode();
        ctx.clearRect(0, 0, w, h); ctx.drawImage(img, 0, 0, w, h);
        const pixels = ctx.getImageData(0, 0, w, h).data, mask = new Uint32Array(Math.ceil(w*h/32));
        const sections = new Uint16Array(16);
        let traits = 0;
        for (let y = 0; y < h; y++) for (let x = 0; x < w; x++) {
          const i = y*w+x;
          if (pixels[i*4+3] <= 75) continue;
          mask[i >>> 5] |= 1 << (i & 31);
          sections[Math.floor(4*y/h)*4+Math.floor(4*x/w)]++;
          traits++;
        }
        if (nouveau && traits < 25) defauts.push({ id, dessin: 'presque vide' });
        silhouettes.push({ id, nouveau, mask, sections, traits });
      } finally { URL.revokeObjectURL(url); }
    }
    return { defauts, silhouettes: silhouettes.map(({mask, sections, ...s})=>({ ...s, mask:[...mask], sections:[...sections] })) };
}

const pop = mot => {
      mot -= (mot >>> 1) & 0x55555555;
      mot = (mot & 0x33333333) + ((mot >>> 2) & 0x33333333);
      return Math.imul((mot+(mot>>>4)) & 0x0f0f0f0f, 0x01010101) >>> 24;
    };

export function comparerFormes(a, b, minimum=0) {
  const somme = a.traits + b.traits;
  if (!somme) return 0;
  let maxInter = 0;
  for (let c=0;c<a.sections.length;c++) maxInter += Math.min(a.sections[c],b.sections[c]);
  if (maxInter/(somme-maxInter)<minimum) return null;
  let inter=0;
  for(let x=0;x<a.mask.length;x++) inter+=pop(a.mask[x]&b.mask[x]);
  return inter/(somme-inter);
}

export async function evaluerCorpus(page, fiches, tailleLot=256) {
  const silhouettes=[], defauts=[];
  for(let i=0;i<fiches.length;i+=tailleLot) {
    const mesure=await page.evaluate(mesurerFormes,fiches.slice(i,i+tailleLot));
    for(const {mask,sections,...m} of mesure.silhouettes) silhouettes.push({...m,mask:new Uint32Array(mask),sections:new Uint16Array(sections)});
    defauts.push(...mesure.defauts);
  }
  return {silhouettes,defauts};
}

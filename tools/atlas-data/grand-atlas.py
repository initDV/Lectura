#!/usr/bin/env python3
"""8 800 illustrations originales à partir de relevés publics épinglés. Pas de données inventées."""
import argparse
from collections import Counter, defaultdict
from itertools import islice
import csv
from hashlib import sha256
import json
from math import cos, floor, isfinite, log10, radians
from pathlib import Path
import re
from statistics import median

from shapely import box, make_valid, normalize
from shapely.geometry import Point, shape
from shapely.strtree import STRtree

from ciel import ARTICLES
from planches import (AQUA, GOLD, GRID, INK, LILAC, MINT, MUTED, ROSE, board, circle,
                      fiche, key, line, num, sidebar, step, text, write)

HERE = Path(__file__).resolve().parent
ORIG = HERE.parent.parent / 'src/modules/atlas/collections'


def data(p):
    return json.loads(p.read_bytes())


def dec(x, precision=4):
    return f'{x:.{precision}g}'.replace('.', ',').replace('e-', 'e−')


def nombre(n):
    return f'{n:,}'.replace(',', ' ')


def number(s):
    try:
        value = float(s)
        return value if isfinite(value) else None
    except (TypeError, ValueError):
        return None


def slug(s):
    return re.sub(r'[^a-z0-9]+', '-', key(s)).strip('-')


def lisible(name):
    # Dans le texte, les sigles et les noms ponctués ne doivent pas couper le segment.
    name = re.sub(r"\bN['’](?=\w)", 'N', name)
    return re.sub(r'\s+', ' ', re.sub(r"[^\w\s’'-]+", ' ', name)).strip()


def article(name):
    return ('d’' if key(name)[:1] in 'aeiouy' else 'de ') + lisible(name)


def reconnu(phrase):
    return not set(key(phrase).split()) & {'ne','n','pas','ni','jamais','aucun','aucune','sans','hypothese','si','not','never'}


def make(ident, nom, chemin, desc, exp, lab, art, datas, note, color, gestures, **extra):
    return dict(fiche(ident, nom, desc, [e for e in exp if reconnu(e)], gestures, board(lab, nom, art, sidebar(datas[0], datas[1], color), note, color)),
                classement=chemin, **extra)


def polys(geom):
    if geom.geom_type == 'Polygon':
        if not geom.is_empty:
            yield geom
    elif geom.geom_type in ('MultiPolygon', 'GeometryCollection'):
        for g in geom.geoms:
            yield from polys(g)


def outline(geom, convert, fill, stroke, width=.9):
    # Les anneaux normalisés ont des sens opposés (trous conservés en SVG natif aussi).
    def ring(coords):
        return 'M' + ' '.join(f'{num(x)} {num(y)}' for x, y in map(convert, list(coords)[:-1])) + 'Z'
    return ''.join(f'<path d="{ring(g.exterior.coords)}{"".join(ring(r.coords) for r in g.interiors)}" fill="{fill}" stroke="{stroke}" stroke-width="{width}"/>'
                   for g in polys(normalize(geom)) if g.area > 0)


def coords(lon, lat):
    return f'{abs(lat):.2f}° {"N" if lat >= 0 else "S"}', f'{abs(lon):.2f}° {"E" if lon >= 0 else "O"}'


def cadre():
    return ''.join(line(x, 65, x, 197, GRID, .6) for x in (56, 102, 148, 194, 240)) + ''.join(line(29, y, 269, y, GRID, .6) for y in (84, 108, 132, 156, 180))


def carte_local(geos, tree, voisines, villes_tree, lon, lat, ident):
    dl = min(22, 2.25 / max(.10, cos(radians(lat))))
    dy = 1.28
    # Recollage de la carte locale de part et d’autre de l’antiméridien.
    art = cadre()
    neighbors = []
    for d in (-360, 0, 360):
        left, right = max(-180, lon - dl - d), min(180, lon + dl - d)
        if left >= right:
            continue
        window = box(left, max(-90, lat - dy), right, min(90, lat + dy))
        conv = lambda p: (149 + (p[0] + d - lon) * 116 / dl, 131 - (p[1] - lat) * 66 / dy)
        for g in sorted(map(int, tree.query(window))):
            geom = geos[g].intersection(window).simplify(.003, preserve_topology=True)
            art += outline(geom, conv, '#24445d', '#6994a8', .8)
        for idx in villes_tree.query(window):
            a,b,i = voisines[int(idx)]
            if i != ident:
                x,y = conv((a,b));neighbors.append(((x-149)**2+(y-131)**2,i,x,y))
    for _, _, x,y in sorted(neighbors)[:28]:
        art += circle(x,y,1.9,'#a5cdda')
    # Repère au sol et coordonnées : ce n’est pas un plan de rues.
    art += circle(149, 131, 12, '#183344', GOLD, 1.4) + circle(149, 131, 4.2, GOLD)
    art += line(149, 113, 149, 121, GOLD) + line(149, 141, 149, 149, GOLD)
    art += line(130, 131, 137, 131, GOLD) + line(161, 131, 168, 131, GOLD)
    art += line(251, 106, 251, 82, INK) + '<path d="M247 87L251 81 255 87" fill="none" stroke="#edf7ff"/>' + text(251, 76, 'N', 10, anchor='middle')
    return art


def echelle(x,y,w,t,k,color):
    return line(x,y,x+w,y,GRID,1.1) + line(x+w*k,y-3,x+w*k,y+3,MUTED,.7) + circle(x+w*t,y,2.3,color)


def villes(p, countries, geos, tree):
    fs = data(p/'ne_10m_populated_places.geojson')['features']
    countries0 = {c['properties']['ADM0_A3']: c['properties'] for c in countries}
    city_name = lambda z: z['NAME_FR'] or z['NAME']
    land_name = lambda z: countries0.get(z['ADM0_A3'], {}).get('NAME_FR') or z['ADM0NAME']
    zz = [f['properties'] for f in fs]
    names = Counter(key(lisible(city_name(z))) for z in zz)
    pairs = Counter((key(lisible(city_name(z))), key(lisible(land_name(z)))) for z in zz)
    voisines = [(*f['geometry']['coordinates'], f['properties']['NE_ID']) for f in fs]
    villes_tree = STRtree([Point(x,y) for x,y,_ in voisines])
    dessins = set()
    used_places = set()
    for f in sorted(fs, key=lambda f: (not f['properties']['ADM0CAP'], f['properties']['SCALERANK'], -f['properties']['POP_MAX'], f['properties']['NE_ID'])):
        z = f['properties']; name = city_name(z); country_id = z['ADM0_A3']
        lon, lat = f['geometry']['coordinates']
        country = land_name(z)
        if not name or not country or not country_id or key(name) in ('', 'sans nom') or not -90 < lat < 90:
            continue
        k = (key(name), country_id, key(z['ADM1NAME'] or ''), round(lon, 2), round(lat, 2))
        if k in used_places:
            continue
        used_places.add(k)
        can = key(lisible(name)); pair = can, key(lisible(country))
        display = name if names[can] == 1 else f'{name} · {country}'
        if pairs[pair] > 1 and z['ADM1NAME']:
            display = f'{name} · {z["ADM1NAME"]} ({country})'
        key_alias = f'localité {z["NE_ID"]}'
        exp = [f'ville {article(name)}'] if names[can] == 1 else []
        if pairs[pair] == 1:
            exp.append(f'ville {article(name)} dans le pays {lisible(country)}')
        if z['ADM0CAP'] and names[can] == 1:
            exp.append(f'capitale {lisible(name)}')
        exp.append(key_alias)
        ll = coords(lon, lat)
        repere = [f'{name} est repérée sur cette carte locale de {country}.', f'Coordonnées : {ll[0]}, {ll[1]}.']
        if z['ADM1NAME']:
            repere.insert(1, f'Division indiquée : {z["ADM1NAME"]}.')
        if z['POP_MAX'] > 0:
            repere.append(f'Estimation Natural Earth (POP_MAX) : {nombre(z["POP_MAX"])} habitants, pas un recensement actuel.')
        art = carte_local(geos, tree, voisines, villes_tree, lon, lat, z['NE_ID'])
        # Position sur les deux axes mondiaux, avec repères équateur et Greenwich.
        art += echelle(298,127,84,(lat+90)/180,.5,GOLD)+echelle(298,162,84,(lon+180)/360,.5,GOLD)
        if art in dessins:
            continue
        dessins.add(art)
        yield make(f'geo-ville-{z["NE_ID"]}', display, ['Géographie', 'Villes', country], ' '.join(repere), exp,
                   'GÉOGRAPHIE / LOCALITÉ', art, ('REPÈRES', [('Latitude', ll[0]), ('Longitude', ll[1]), ('Pays ou territoire', country)]),
                   'Carte régionale · points secondaires : localités voisines · Natural Earth', GOLD,
                   [step('ville|localite|point|centre', [133, 115, 32, 32], 'point sur la carte|centre de la carte'), step('latitude|longitude|coordonnees', [287, 91, 103, 81], 'coordonnees de la ville')])


def regions(p, countries):
    ff = data(p/'ne_10m_admin_1_states_provinces.geojson')['features']
    cn = {c['properties']['ADM0_A3']: c['properties']['NAME_FR'] for c in countries}
    props = lambda f: f['properties']
    nam = lambda z: z['name_fr'] or z['name']
    buckets = defaultdict(list)
    for f in ff:
        z = props(f)
        if f['geometry'] and nam(z) and z['admin'] and slug(z['adm1_code'] or ''):
            buckets[z['adm0_a3']].append(f)
    all_props = [props(f) for fs in buckets.values() for f in fs]
    country_name = lambda z: cn.get(z['adm0_a3']) or z['admin']
    names = Counter(key(lisible(nam(z))) for z in all_props)
    pairs = Counter((key(lisible(nam(z))), key(lisible(country_name(z)))) for z in all_props)
    # Un tour par pays dans la couche avant d’en prendre une deuxième, etc.
    for fs in buckets.values():
        fs.sort(key=lambda f: (props(f)['scalerank'], props(f)['adm1_code']))
    for i in range(max(map(len, buckets.values()))):
        for c in sorted(buckets):
            if len(buckets[c]) <= i:
                continue
            f = buckets[c][i]; z = props(f); name = nam(z); country = country_name(z)
            geom = make_valid(shape(f['geometry']))
            # Une grande étendue en longitude (île coupée par ±180°) exige une carte dédiée.
            if geom.is_empty or geom.area <= 0:
                continue
            a, b, X, Y = geom.bounds
            if X-a > 160 or X <= a or Y <= b:
                continue
            aspect = max(.08, cos(radians((b+Y)/2)))
            scale = min(223 / ((X-a)*aspect), 115 / (Y-b))
            conv = lambda q: (149 + (q[0]-(a+X)/2)*aspect*scale, 131 - (q[1]-(b+Y)/2)*scale)
            g = geom.simplify(.18 / scale, preserve_topology=True)
            art = cadre() + outline(g, conv, '#315d51', MINT, 1.25)
            k = geom.representative_point()
            x, y = conv((k.x, k.y))
            art += circle(x,y,3.2,GOLD) + circle(x,y,7,'none',GOLD,.9)
            ll = coords(k.x,k.y)
            can = key(lisible(name))
            exp = [f'région administrative {article(name)}'] if names[can] == 1 else []
            if pairs[can,key(lisible(country))] == 1:
                exp += [f'région {article(name)} dans le pays {lisible(country)}']
            code = lisible(z['adm1_code'].replace('+',' plus '))
            exp += [f'code région {code}']
            display = f'{name} · {country}'
            yield make(f'geo-region-{slug(z["adm1_code"])}', display, ['Géographie','Régions',country],
                       f'Contour de {display} dans Natural Earth. Le point est situé à l’intérieur de la forme : {ll[0]}, {ll[1]}. Il ne représente pas une capitale. Code de la source : {z["adm1_code"]}.',
                       exp, 'GÉOGRAPHIE / DIVISION ADMINISTRATIVE', art, ('REPÈRES', [('Pays ou territoire', country), ('Latitude du repère', ll[0]), ('Longitude du repère', ll[1])]),
                       'Contour Natural Earth · point indicatif · nord en haut', MINT,
                       [step('region|contour|division', [27,66,244,131], 'contour de la region'), step('point|repere|coordonnees', [x-7,y-7,14,14], 'point de repere')])


def etoiles(p):
    fs = data(p/'stars.6.json')['features']; meta = data(p/'starnames.json')
    rows = [(int(s['id']), *s['geometry']['coordinates'], s['properties']['mag'], number(s['properties'].get('bv'))) for s in fs]
    names = Counter(key(v['name']) for v in meta.values() if v.get('name'))
    for sid, lon, lat, mag, bv in sorted(rows, key=lambda r: (not meta.get(str(r[0]),{}).get('name'), r[3], r[0])):
        props = meta.get(str(sid), {}); official = props.get('name', '').strip()
        if official and names[key(official)] != 1:
            official = ''
        name = official or f'HIP {sid}'
        con = ARTICLES.get(props.get('c'), '')
        conname = f'Constellation {con}' if con else 'Repères J2000'
        ra = (lon % 360) / 15; hh = int(ra); mm = int((ra-hh)*60); ss = int(((ra-hh)*60-mm)*60)
        arep = f'{hh:02d} h {mm:02d} m {ss:02d} s'
        decl = f'{lat:+.3f}°'.replace('.', ',')
        s2 = max(.15,cos(radians(lat)))
        art = cadre()
        for rid, a, b, m, _ in rows:
            dy = b-lat
            if rid == sid or abs(dy) >= 10:
                continue
            dx = ((a-lon+180)%360-180)*s2
            if abs(dx) < 17:
                art += circle(149 - dx*6.8, 131 - dy*6.55, max(.7, 2.8 - .32*m), '#a4b8d3')
        tinta = AQUA if bv is not None and bv < .2 else GOLD if bv is not None and bv > .85 else INK
        art += circle(149,131,12,'none',AQUA,1.25) + circle(149,131,max(1.2,4.4-.43*mag),tinta)
        art += line(149,112,149,118,AQUA) + line(149,144,149,150,AQUA) + line(129,131,136,131,AQUA) + line(162,131,169,131,AQUA)
        # Déc. indiquée sur une petite échelle à droite du champ (le pôle n’est pas un horizon).
        y = 68 + (90-lat)/180*118
        art += line(263,68,263,186,'#4a718b',.8) + circle(263,y,2.3,LILAC)
        code = f'HIP {sid}'
        exp = [f'étoile {code}']
        if official and key(official):
            exp.insert(0, f'étoile {official}')
        h = props.get('hd','').replace('\u2009',' ')
        if re.fullmatch(r'HD \d+', h):
            exp.append(f'étoile {h}')
        yield make(f'ciel-etoile-hip-{sid}', name, ['Astronomie','Étoiles',conname],
                   f'{code}'+(f' ({official})' if official else '')+(f', dans la constellation {con}' if con else '')+
                   f'. Magnitude apparente {dec(mag)} ; ascension droite {arep}, déclinaison {decl} (J2000). Le champ montre les étoiles voisines du catalogue, pas leur distance physique.',
                   exp, f'ASTRONOMIE / ÉTOILE · {code}', art, ('J2000', [('Ascension droite',arep),('Déclinaison',decl),('Magnitude',dec(mag))]),
                   'Champ stellaire J2000 · nord en haut · est à gauche', AQUA,
                   [step('etoile|hip|champ', [129,112,40,38], 'etoile au centre'), step('magnitude|declinaison|ascension droite', [287,91,103,106], 'coordonnees celestes')])


def exoplanetes(p):
    with (p/'confirmed_exoplanets.csv').open(encoding='utf-8', newline='') as file:
        fs = list(csv.DictReader(file))
    groups = defaultdict(list)
    for z in fs:
        ns = [number(z[k]) for k in ('pl_orbper','pl_orbsmax','pl_radj')]
        if z['pl_controvflag'] == '0' and all(v is not None and v > 0 for v in ns) and all(z[k] in ('','0') for k in ('pl_orbperlim','pl_orbsmaxlim','pl_radjlim')):
            groups[z['pl_hostname']].append((z,*ns))
    order = sorted(groups, key=lambda n: (min(number(x[0]['st_dist']) or float('inf') for x in groups[n]), n))
    for i in range(max(map(len,groups.values()))):
        for host in order:
            rs = groups[host]
            if len(rs) <= i:
                continue
            z, period, axis, radius = rs[i]
            planet = z['pl_name']
            spoken = lisible(planet.replace('.', ' point ').replace(' N ', ' nord '))
            # Échelles logarithmiques communes : positions comparables entre cartes, unités précisées.
            art = ''
            for j,(label,v,lo,hi,rd,col) in enumerate([('PÉRIODE',period,-1,5,365.256,LILAC),('DEMI-GRAND AXE',axis,-3,2,1,AQUA),('RAYON',radius,-2,1,0.0892,GOLD)]):
                y = 87+j*43
                pos = lambda value: 35+227*max(0,min(1,(log10(value)-lo)/(hi-lo)))
                art += text(35,y-8,label,10,MUTED)+line(35,y+4,262,y+4,GRID,3.5)
                art += ''.join(line(pos(10**k),y,pos(10**k),y+8,'#56718b',.8) for k in range(lo,hi+1))
                art += line(pos(rd),y-1,pos(rd),y+14,INK,.8)+circle(pos(v),y+4,4.1,col,FIELD_COLOR,.9)
            art += line(37,194,37,187,INK,.8)+text(44,194,'Terre',9.5,MUTED)+circle(108,190,3.1,AQUA)+text(115,194,planet,9.5,INK,max_width=144)
            yield make(f'ciel-exoplanete-{slug(planet)}', planet, ['Astronomie','Exoplanètes','Orbites et rayons'],
                       f'Planète du système {host}. Période : {dec(period)} jours ; demi-grand axe : {dec(axis)} UA ; rayon : {dec(radius)} rayons de Jupiter. Comparaison avec la Terre en échelles logarithmiques. Valeurs de l’instantané NASA Exoplanet Archive, pas une illustration de la surface.',
                       [f'exoplanète {spoken}',f'planète extrasolaire {spoken}',f'identifiant exoplanète {lisible(planet).replace(" N "," nord ") }'], 'ASTRONOMIE / EXOPLANÈTE', art,
                       ('MESURES', [('Période',f'{dec(period)} j'),('Demi-grand axe',f'{dec(axis)} UA'),('Rayon',f'{dec(radius)} Rj')]),
                       'Positions logarithmiques · valeurs publiées · NASA Exoplanet Archive', LILAC,
                       [step('orbite|periode|rotation', [31,73,235,27], 'periode orbitale'), step('axe|distance|ua', [31,116,235,27], 'demi grand axe'), step('rayon|taille|jupiter',[31,159,235,27], 'rayon de la planete')])


FIELD_COLOR = '#11263d'
CLASSES = {'Aves': ('Oiseaux',305), 'Mammalia': ('Mammifères',290), 'Insecta': ('Insectes',180),
           'Reptilia': ('Reptiles',65), 'Amphibia': ('Amphibiens',8), 'Arachnida': ('Arachnides',50), 'Autres': ('Autres invertébrés',2)}


def animaux(p):
    existing = {key(f['espece']) for f in data(ORIG/'animalier.json') if f.get('espece')}
    groups = defaultdict(list)
    with (p/'observations.csv').open(encoding='utf-8-sig',newline='') as file:
        for z in csv.DictReader(file):
            s = z['species']; m = number(z['body mass'])
            if re.fullmatch(r'[A-Z][a-z]+ [a-z][a-z-]+', s) and m and 1e-10 <= m <= 1e5 and z['body mass - units']=='kg' and key(s) not in existing|{'homo sapiens'}:
                groups[s].append((m,z))
    by = defaultdict(lambda: defaultdict(list))
    for name, measurements in groups.items():
        z = measurements[0][1]; cl = z['class'] if z['class'] in CLASSES else 'Autres'
        by[cl][z['order'] or z['family'] or 'Classement AnimalTraits'].append((name,measurements))
    dessins = set()
    for cl,(label,count) in CLASSES.items():
        orders = by[cl]; seen = 0
        for a in orders.values():
            a.sort(key=lambda r: (-len(r[1]),r[0]))
        for i in range(max(map(len,orders.values()))):
            for order in sorted(orders):
                if len(orders[order]) <= i or seen == count:
                    continue
                name, measurements = orders[order][i]; masses = sorted(m for m,z in measurements)
                mid, low, high = median(masses), min(masses), max(masses)
                pos = lambda m:35+227*max(0,min(1,(log10(m)+10)/15))
                art = text(35,77,'MASSE CORPORELLE (kg) · LOG',10.2,MINT)+line(35,100,262,100,GRID,2)
                for tick in (-10,-7,-4,-1,2,5):
                    x=pos(10**tick);art+=line(x,94,x,107,MUTED,.9)+text(x,121,f'10^{tick}',8.6,MUTED,anchor='middle')
                art += line(pos(low),100,pos(high),100,MINT,4) + circle(pos(mid),100,5,GOLD,FIELD_COLOR,1.2)
                # Affiche les points sur une échelle locale linéaire graduée en unité explicite.
                exponent = floor(log10(low)); lo, hi = 10**exponent, 10**(exponent+1)
                if high > hi: hi = 10**(floor(log10(high))+1)
                art += text(35,142,'DÉTAIL DES RELEVÉS (kg)',9.4,MUTED)+line(35,157,262,157,GRID,.8)
                art += text(35,177,dec(lo),8.6,MUTED)+text(262,177,dec(hi),8.6,MUTED,anchor='end')
                for j,m in enumerate(masses):
                    x=35+227*(m-lo)/(hi-lo);art+=circle(x,157+(j%3-1)*4,2.15,LILAC)
                trait = None
                for col, unit, nom, a,b, paint in [('brain size','kg','Masse cérébrale',-13,1,AQUA),('metabolic rate','W','Métabolisme',-8,4,ROSE)]:
                    values = [number(z[col]) for _,z in measurements if z[col+' - units']==unit and number(z[col]) and number(z[col])>0]
                    if values:
                        v = median(values);trait = nom, f'{dec(v)} {unit}'
                        art += text(35,194,nom,9.4,paint)+echelle(139,191,122,max(0,min(1,(log10(v)-a)/(b-a))),(0-a)/(b-a),paint)
                        break
                signature = re.sub(r'<text [^>]*>.*?</text>', '', art)
                if signature in dessins:
                    continue
                dessins.add(signature)
                seen += 1
                refs = sorted({z['inTextReference'].strip() for _,z in measurements if z['inTextReference'].strip()})
                family = measurements[0][1]['family'] or order
                mesure = f' {trait[0]} (médiane) : {trait[1]}.' if trait else ''
                supplementary=f' Références des observations : {" ; ".join(refs[:3])}'+(' et al.' if len(refs)>3 else '')+'.' if refs else ''
                yield make(f'animal-mesures-{slug(name)}', name, ['Animalier',label,order],
                           f'{name} ({family}). Médiane de {len(masses)} relevé(s) de masse dans AnimalTraits : {dec(mid)} kg ; intervalle {dec(low)}–{dec(high)} kg. Il s’agit des relevés publiés, pas des limites de l’espèce.'+mesure+supplementary,
                           [f'espèce {name}',name], 'ANIMALIER / MESURES PUBLIÉES', art, ('ANIMALTRAITS', [('Famille',family),('Médiane',f'{dec(mid)} kg'),trait or ('Relevés',str(len(masses)))]),
                           'AnimalTraits · médiane et étendue · points : relevés', MINT,
                           [step('masse|poids|mediane', [31,67,236,60], 'masse corporelle'), step('releves|mesures|observations', [31,132,236,49], 'releves de masse')], espece=name)
        if seen != count:
            raise ValueError((cl, seen, count))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('sources', type=Path)
    parser.add_argument('sortie', type=Path)
    args = parser.parse_args()
    source,out = args.sources,args.sortie
    for n, info in data(HERE/'sources-grand-atlas.json').items():
        if sha256((source/n).read_bytes()).hexdigest() != info['sha256']:
            raise ValueError(f'Source non conforme : {n}')
    countries = data(source/'ne_50m_admin_0_countries.geojson')['features']
    geos = [make_valid(shape(c['geometry'])) for c in countries if c['geometry']]
    tree = STRtree(geos)
    lots = [('villes',4500,villes(source,countries,geos,tree)),('regions',700,regions(source,countries)),
            ('etoiles',1700,etoiles(source)),('exoplanetes',1000,exoplanetes(source)),('mesures-animales',900,animaux(source))]
    for name, count, rows in lots:
        cards = list(islice(rows,count))
        # Les villes sont scindées en trois fichiers sources pour faciliter revue et transfert Git.
        if name == 'villes':
            for start in range(0,count,1500):
                write(out, f'villes-{1+start//1500}', cards[start:start+1500],1500)
        else:
            write(out,name,cards,count)


if __name__ == '__main__':
    main()

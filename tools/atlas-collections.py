#!/usr/bin/env python3
"""Construit les ressources compactes Atlas depuis les instantanés documentés.

Usage : python3 tools/atlas-collections.py DOSSIER_SOURCES
Les dessins sont d'origine Lectura. Voir docs/ATLAS-SOURCES.md pour les données.
"""
import argparse
from collections import defaultdict
from html import escape
import json
import math
from pathlib import Path
import re
import unicodedata

OUT = Path(__file__).resolve().parents[1] / 'src/modules/atlas/collections'
INK, SOFT, MINT, CYAN, AMBER, VIOLET = '#edf8ff', '#afc8dc', '#a3efdc', '#7ad6ee', '#ffdc9b', '#cdbbff'
PANEL, FIELD, EDGE, GRID = '#111f32', '#142b41', '#416780', '#2d4b62'
GRAPH = (29, 65, 258, 141)


def fold(s):
    return ''.join(c for c in unicodedata.normalize('NFD', s.lower()) if not unicodedata.combining(c))


def slug(s):
    return re.sub('[^a-z0-9]+', '-', fold(s)).strip('-')


def uniq(values):
    return list(dict.fromkeys(x for x in values if x))


def rect(x, y, w, h, fill, stroke='none', radius=0):
    return f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{radius}" fill="{fill}" stroke="{stroke}"/>'


def dot(x, y, r, color=MINT):
    return f'<circle cx="{x}" cy="{y}" r="{r}" fill="{color}"/>'


def path(flat, fill='none', stroke=CYAN, width=2, closed=False):
    return f'<path d="M{" ".join(map(str, flat))}{"Z" if closed else ""}" fill="{fill}" stroke="{stroke}" stroke-width="{width}"/>'


def text(x, y, label, size=17, color=INK, width=370, weight=650):
    # Explicit size and simple shapes: also supported by Lectura's native Canvas SVG reader.
    size = min(size, round(width / max(1, .62 * len(label)), 1))
    return f'<text x="{x}" y="{y}" text-anchor="middle" font-family="sans-serif" font-size="{size}" font-weight="{weight}" fill="{color}">{escape(label)}</text>'


def grid(x, y, w, h, cols, rows):
    d = ''.join(f'M{x+round(i*w/cols)} {y}v{h}' for i in range(1, cols))
    d += ''.join(f'M{x} {y+round(i*h/rows)}h{w}' for i in range(1, rows))
    return rect(x, y, w, h, FIELD, EDGE, 7) + f'<path d="{d}" fill="none" stroke="{GRID}"/>'


def board(title, content, footer):
    return ('<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 420 248"><g stroke-linecap="round" stroke-linejoin="round">'
            + rect(12, 13, 396, 221, PANEL, EDGE, 14) + text(210, 42, title, 19, SOFT)
            + path([25, 52, 395, 52], stroke=EDGE, width=1) + content + text(210, 222, footer, 13, SOFT) + '</g></svg>')


def step(words, area, continued, trace=None):
    return dict(mots=words, zone=area, suite=continued, trajet=trace)


def card(id, name, description, expressions, steps, drawing):
    return dict(id=id, nom=name, description=description, expressions=uniq(expressions), rappels=[], scenario=steps, svg=drawing)


def save(stem, rows, count):
    assert len(rows) == count, (stem, len(rows), count)
    assert len({r['id'] for r in rows}) == count
    OUT.mkdir(parents=True, exist_ok=True)
    (OUT / f'{stem}.json').write_text('[\n' + ',\n'.join('  ' + json.dumps(r, ensure_ascii=False, separators=(',', ':')) for r in rows) + '\n]\n', encoding='utf-8')
    print(f'{stem} : {count} fiches')


def features(source):
    return json.loads(source.read_text(encoding='utf-8'))['features']


def group_coords(geom):
    coords, typ = geom['coordinates'], geom['type']
    return [coords[0]] if typ == 'Polygon' else [p[0] for p in coords] if typ == 'MultiPolygon' else [coords] if typ == 'LineString' else coords


def angle(x):
    return (x + 180) % 360 - 180


def fit(groups, box=GRAPH, sky=False, closure=False):
    """Projection locale équidistante corrigée en longitude, avec coupure hors emprise."""
    lon = sorted({x % 360 for g in groups for x, _ in g})
    start = lon[(max(range(len(lon)), key=lambda i: (lon[(i+1) % len(lon)] - lon[i]) % 360) + 1) % len(lon)]
    lats = [y for g in groups for _, y in g]
    lon1, lon2 = min((x-start) % 360 for x in lon), max((x-start) % 360 for x in lon)
    lat1, lat2 = min(lats), max(lats)
    midlon, midlat = angle(start + (lon1+lon2)/2), (lat1+lat2)/2
    cf = max(.17, math.cos(math.radians(midlat)))
    x, y, w, h = box
    z = min((w-14)/max(1e-7, (lon2-lon1)*cf), (h-14)/max(1e-7, lat2-lat1))

    def point(a, b):
        return [round(x+w/2 + (1 if not sky else -1)*z*cf*((a-start) % 360-(lon1+lon2)/2), 1), round(y+h/2-z*(b-midlat), 1)]

    def reduce(points):
        keeps = [0, len(points)-1]
        pending = [(0, len(points)-1)]
        while pending:
            a, b = pending.pop()
            ax, ay = points[a]; dx, dy = points[b][0]-ax, points[b][1]-ay
            norm = dx*dx + dy*dy
            dim, pos = .85**2, None
            for i in range(a+1, b):
                u, v = points[i][0]-ax, points[i][1]-ay
                t = max(0, min(1, (u*dx+v*dy)/norm)) if norm else 0
                d = (u-t*dx)**2+(v-t*dy)**2
                if d > dim: dim, pos = d, i
            if pos is not None:
                keeps.append(pos); pending.extend(((a, pos), (pos, b)))
        result = []
        for i in sorted(set(keeps)):
            xy = [round(t) for t in points[i]]
            if not result or result[-2:] != xy: result.extend(xy)
        return result

    lines = [reduce([point(*p) for p in g]) for g in groups if len(g)>1]
    lines = [p for p in lines if len(p) >= (8 if closure else 4)]
    return lines, point, (midlon, midlat)


def longline(lines):
    return max(lines, key=lambda a: sum(math.hypot(a[i]-a[i-2], a[i+1]-a[i-1]) for i in range(2,len(a),2)))


def coord(x, pos, neg):
    return f'{abs(x):.1f}° {pos if x >= 0 else neg}'.replace('.', ',')


def locator(lon, lat, caption='Position'):
    x, y = round(349 + lon*46/180), round(116 - lat*29/90)
    art = (text(349, 77, caption, 15, MINT, 103) + grid(302, 84, 94, 64, 4, 4)
           + dot(x,y,5,'#25576b') + dot(x,y,2.7,AMBER)
           + text(349, 171, coord(lat, 'N', 'S'), 16, INK, 105) + text(349, 193, coord(lon, 'E', 'O'), 16, SOFT, 105))
    return art


def nom_expressions(prefix, name):
    return [prefix + p + name for p in (' ', ' de ', ' du ', ' des ', ' de la ', ' de l’', ' d’')]


CONTINENTS = dict(Africa='Afrique', Europe='Europe', Asia='Asie', Oceania='Océanie', Antarctica='Antarctique',
                  **{'North America':'Amérique du Nord','South America':'Amérique du Sud'})
RIVER_FR = {'nile':'Nil','niger':'Niger','senegal':'Sénégal','congo':'Congo','amazon':'Amazone','yangtze':'Yangtsé',
            'rhine':'Rhin','danube':'Danube','ganges':'Gange','zambezi':'Zambèze','yellow':'fleuve Jaune',
            'euphrates':'Euphrate','tigris':'Tigre','black-volta':'Mouhoun','white-volta':'Nakambé','volta':'Volta',
            'gambia':'Gambie','mekong':'Mékong','thames':'Tamise','tagus':'Tage','douro':'Douro',
            'elbe':'Elbe','dnieper':'Dniepr','ob':'Ob','yenisei':'Ienisseï','lena':'Léna','amur':'Amour',
            'po':'Pô','ebro':'Èbre','rhone':'Rhône','st-lawrence':'Saint-Laurent','white-nile':'Nil Blanc','blue-nile':'Nil Bleu'}
GEO_STAGE = [24, 58, 266, 150]
RIGHT = [296, 61, 103, 142]


def geographie(base):
    def f(name): return features(base / 'terre' / f'ne_50m_{name}.geojson')
    cities = {r['properties']['adm0_a3']: r for r in f('populated_places_simple') if r['properties']['adm0cap']==1}
    territories = sorted(f('admin_0_countries'), key=lambda p: (p['properties']['TYPE']!='Sovereign country', p['properties']['TYPE']!='Country', -p['properties']['POP_EST']))
    rows = []
    for ft in territories:
        pr=ft['properties']; code=pr['ADM0_A3'].lower(); fr=pr['NAME_FR'] or pr['NAME']; en=pr['NAME_EN'] or pr['NAME']
        if not fr or not ft.get('geometry') or pr['CONTINENT'] not in CONTINENTS or pr['TYPE']=='Disputed': continue
        groups = sorted(group_coords(ft['geometry']), key=lambda g: len(g), reverse=True)[:18]
        rings, at, center = fit(groups, closure=True)
        if not rings: continue
        cap = cities.get(pr['ADM0_A3'])
        mark = at(*cap['geometry']['coordinates']) if cap else None
        name = cap['properties']['name'] if cap else None
        if mark and not (28 <= mark[0] <= 286 and 64 <= mark[1] <= 207): mark = None
        contour = ''.join(path(r, '#255762', MINT, 1.9, closed=True) for r in rings)
        art = grid(*GRAPH, 6, 4) + contour + locator(*center, caption='Sur le globe')
        steps = [step('carte|contour|frontieres|outline',GEO_STAGE,'contour du territoire|frontieres du pays|country outline',longline(rings)),
                 step('globe|position|latitude|longitude|location',RIGHT,'situer sur le globe|position geographique|location on the globe')]
        region = CONTINENTS[pr['CONTINENT']]
        if mark:
            a,b=mark
            art += dot(a,b,6,'#152537')+dot(a,b,3.7,AMBER)+text(349, 77, 'Capitale repère', 15, MINT, 105) if False else ''
            # Garder le nom à droite, hors du fond de carte.
            art = grid(*GRAPH, 6, 4) + contour + dot(a,b,6,PANEL) + dot(a,b,3.7,AMBER)
            art += text(349, 79, 'Capitale repère', 14, AMBER, 102)+text(349,106,name,19,INK,104)
            art += locator(*center, caption='') .replace('y="77"', 'y="77"', 1) if False else ''
            x,y=round(349+center[0]*45/180), round(159-center[1]*23/90)
            art += grid(303,126,92,64,4,4)+dot(x,y,3.5,MINT)
            steps[1] = step(f'capitale|{name}|capital',RIGHT,f'sa capitale|capitale {name}|the capital is',[a,b,297,107] if [a,b]!=[297,107] else None)
        caption = f'{region} · limites simplifiées'
        description = f'Carte schématique : {fr}, {region}.'+(f' Repère de capitale : {name}.' if mark else '')
        rows.append(card('geo-territoire-'+code, fr, description, nom_expressions('carte',fr)+[f'map of {en}'], steps,
                         board('Carte · '+region, art, caption)))
        if len(rows)==200: break
    save('territoires', rows, 200)

    # Les arcs lacustres artificiels du jeu de cours d'eau ne sont pas des fleuves supplémentaires.
    groups = defaultdict(list)
    for ft in f('rivers_lake_centerlines'):
        p=ft['properties']; label=p['name_en'] or p['name']
        if label and p['featurecla']=='River': groups[slug(label)].append((p,ft['geometry'],label))
    rows=[]
    priority = {'nile','niger','senegal','congo','amazon','black-volta','white-volta','volta','gambia','danube','rhine','yangtze','zambezi'}
    ordered = sorted(groups.items(), key=lambda a: (a[0] not in priority,min(g[0]['scalerank'] for g in a[1]),a[0]))
    for key, layers in ordered:
        if not key: continue
        # Évite d'assembler des homonymes sur plusieurs continents : retenir le tronçon principal.
        p, geom, en = max(layers, key=lambda layer: sum(len(c) for c in group_coords(layer[1])))
        lines,_,center=fit(group_coords(geom))
        if not lines: continue
        fr=RIVER_FR.get(key,en)
        art=grid(*GRAPH,6,4)+''.join(path(q,stroke=CYAN,width=3) for q in lines)+locator(*center)
        steps=[step('cours|fleuve|riviere|riviere|trace|river|course',GEO_STAGE,'trace du cours d eau|le cours du fleuve|the river course',longline(lines)),
               step('position|carte|repere|latitude|longitude|location',RIGHT,'repere geographique|situer le cours d eau|river location')]
        expr=nom_expressions('cours du fleuve',fr)+[f'fleuve {fr}',f'rivière {fr}',f'{en} river',f'river {en}',f'carte du fleuve {fr}']
        rows.append(card('geo-cours-'+key,fr,f'Tracé simplifié d’un tronçon de {fr}, dessiné à partir des coordonnées Natural Earth.',expr,steps,
                         board('Cours d’eau · '+fr,art,'Tronçon cartographié · nord en haut')))
        if len(rows)==180: break
    save('cours-eau',rows,180)

    rows, seen = [], set()
    order = sorted(f('lakes'),key=lambda ft:(ft['properties']['scalerank'],ft['properties']['min_zoom'], -(len(group_coords(ft['geometry'])[0]))))
    for ft in order:
        pr=ft['properties']; en=pr['name_en'] or pr['name']; name=pr['name_fr'] or en
        if not en or not name: continue
        key=slug(en)
        if key in seen or not key: continue
        is_reservoir=pr['featurecla']=='Reservoir'
        proper=bool(re.match(r'(?i)^(lac|grand lac|mer|réservoir|retenue)\b',name))
        fr=name if proper else ('Retenue · ' if is_reservoir else 'Lac ') + name
        lines,_,center=fit(group_coords(ft['geometry']),closure=True)
        if not lines: continue
        art=grid(*GRAPH,6,4)+''.join(path(r,'#285d7b',CYAN,2.1,True) for r in lines)+locator(*center)
        steps=[step('lac|retenue|rive|contour|shore|shoreline|lake',GEO_STAGE,'le contour du lac|les rives du lac|the shoreline',longline(lines)),
               step('position|coordonnees|latitude|longitude|location',RIGHT,'coordonnees du lac|situer sur le globe|location of the lake')]
        expr=[fr, f'carte de {fr}', f'map of {en}', en if fold(en).startswith('lake ') else 'Lake '+en]
        rows.append(card('geo-lac-'+key,fr,f'Contour approximatif et repère géographique de {fr}.',expr,steps,
                         board(('Retenue · ' if is_reservoir else 'Lac · ')+name,art,'Rives simplifiées · nord en haut')))
        seen.add(key)
        if len(rows)==164: break
    save('lacs',rows,164)

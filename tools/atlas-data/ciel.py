#!/usr/bin/env python3
"""Cartes originales à partir des coordonnées J2000 de d3-celestial (voir sources/ciel)."""
import argparse
from collections import defaultdict
import json
from math import atan2, cos, degrees, hypot, pi, radians, sin
from pathlib import Path
import re

from planches import (AQUA, GOLD, INK, LILAC, MINT, MUTED, PLOT, INFO, board,
                      circle, dot_grid, fiche, line, path, region, sidebar, step, text, write)

# Le d3-celestial amont donne des noms et des positions, pas les articles français.
ARTICLES = {
    'And': 'd’Andromède', 'Ant': 'de la Machine pneumatique', 'Aps': 'de l’Oiseau de paradis',
    'Aqr': 'du Verseau', 'Aql': 'de l’Aigle', 'Ara': 'de l’Autel', 'Ari': 'du Bélier',
    'Aur': 'du Cocher', 'Boo': 'du Bouvier', 'Cae': 'du Burin', 'Cam': 'de la Girafe',
    'Cnc': 'du Cancer', 'CVn': 'des Chiens de chasse', 'CMa': 'du Grand Chien',
    'CMi': 'du Petit Chien', 'Cap': 'du Capricorne', 'Car': 'de la Carène',
    'Cas': 'de Cassiopée', 'Cen': 'du Centaure', 'Cep': 'de Céphée', 'Cet': 'de la Baleine',
    'Cha': 'du Caméléon', 'Cir': 'du Compas', 'Col': 'de la Colombe', 'Com': 'de la Chevelure de Bérénice',
    'CrA': 'de la Couronne australe', 'CrB': 'de la Couronne boréale', 'Crv': 'du Corbeau',
    'Crt': 'de la Coupe', 'Cru': 'de la Croix du Sud', 'Cyg': 'du Cygne', 'Del': 'du Dauphin',
    'Dor': 'de la Dorade', 'Dra': 'du Dragon', 'Equ': 'du Petit Cheval', 'Eri': 'de l’Éridan',
    'For': 'du Fourneau', 'Gem': 'des Gémeaux', 'Gru': 'de la Grue', 'Her': 'd’Hercule',
    'Hor': 'de l’Horloge', 'Hya': 'de l’Hydre', 'Hyi': 'de l’Hydre mâle', 'Ind': 'de l’Indien',
    'Lac': 'du Lézard', 'Leo': 'du Lion', 'LMi': 'du Petit Lion', 'Lep': 'du Lièvre',
    'Lib': 'de la Balance', 'Lup': 'du Loup', 'Lyn': 'du Lynx', 'Lyr': 'de la Lyre',
    'Men': 'de la Table', 'Mic': 'du Microscope', 'Mon': 'de la Licorne', 'Mus': 'de la Mouche',
    'Nor': 'de la Règle', 'Oct': 'de l’Octant', 'Oph': 'd’Ophiuchus', 'Ori': 'd’Orion',
    'Pav': 'du Paon', 'Peg': 'de Pégase', 'Per': 'de Persée', 'Phe': 'du Phénix', 'Pic': 'du Peintre',
    'Psc': 'des Poissons', 'PsA': 'du Poisson austral', 'Pup': 'de la Poupe', 'Pyx': 'de la Boussole',
    'Ret': 'du Réticule', 'Sge': 'de la Flèche', 'Sgr': 'du Sagittaire', 'Sco': 'du Scorpion',
    'Scl': 'du Sculpteur', 'Sct': 'de l’Écu de Sobieski', 'Ser': 'du Serpent', 'Sex': 'du Sextant',
    'Tau': 'du Taureau', 'Tel': 'du Télescope', 'Tri': 'du Triangle', 'TrA': 'du Triangle austral',
    'Tuc': 'du Toucan', 'UMa': 'de la Grande Ourse', 'UMi': 'de la Petite Ourse',
    'Vel': 'des Voiles', 'Vir': 'de la Vierge', 'Vol': 'du Poisson volant', 'Vul': 'du Petit Renard',
}
NOM_EN = {'Cir': 'Drawing Compass', 'Pyx': 'Mariner’s Compass', 'UMa': 'Great Bear',
          'UMi': 'Little Bear', 'Cru': 'Southern Cross', 'Cnc': 'Crab', 'Cet': 'Sea Monster'}
EXTRAS = {
    'Oph': ['constellation du Serpentaire', 'constellation Serpentaire'],
    'Hya': ['constellation de l’Hydre femelle'],
    'Ser': ['constellation Serpens Caput', 'constellation Serpens Cauda'],
}

TYPES = {'s': ('Galaxie spirale', 'galaxie', 'galaxy'), 'e': ('Galaxie elliptique', 'galaxie', 'galaxy'),
         'i': ('Galaxie', 'galaxie', 'galaxy'), 'gc': ('Amas globulaire', 'amas', 'cluster'),
         'oc': ('Amas ouvert', 'amas', 'cluster'), 'pn': ('Néb. planétaire', 'nébuleuse', 'nebula'),
         'sfr': ('Région H II', 'nébuleuse', 'nebula'), 'snr': ('Rémanent', 'nébuleuse', 'nebula'),
         'rn': ('Néb. par réflexion', 'nébuleuse', 'nebula')}
TYPE_SPECIAL = {
    16: ('Amas et nébuleuse', 'nébuleuse', 'nebula'),
    24: ('Nuage stellaire', 'nuage stellaire', 'star cloud'),
    40: ('Double visuelle', 'étoile double', 'double star'),
    73: ('Astérisme', 'astérisme', 'asterism'),
    82: ('Galaxie à sursaut', 'galaxie', 'galaxy'),
    85: ('Galaxie lenticulaire', 'galaxie', 'galaxy'),
    86: ('Galaxie E/S0', 'galaxie', 'galaxy'),
    102: ('Galaxie lenticulaire', 'galaxie', 'galaxy'),
}
SPECIAL = {
    1: 'M1 (NGC 1952) est un rémanent de supernova, la nébuleuse du Crabe.',
    16: 'M16 désigne l’amas ouvert NGC 6611 associé à la nébuleuse de l’Aigle.',
    24: 'M24 est un nuage d’étoiles de la Voie lactée dans le Sagittaire, et non un amas unique.',
    40: 'M40 (Winnecke 4) est une étoile double visuelle, et non une nébuleuse.',
    51: 'M51 associe la galaxie du Tourbillon (NGC 5194) et sa compagne NGC 5195, comptées comme une seule entrée.',
    73: 'M73 (NGC 6994) est un astérisme de quatre étoiles, et non un amas physique.',
    76: 'M76 est une seule nébuleuse planétaire (NGC 650/651), la Petite Haltère.',
    82: 'M82 (NGC 3034) est la galaxie du Cigare, connue pour sa formation stellaire intense.',
    86: 'M86 (NGC 4406) est une galaxie de l’amas de la Vierge, classée elliptique ou lenticulaire selon la source.',
    102: 'Identification discutée : cette carte suit la convention d3-celestial/SEDS qui associe M102 à la galaxie lenticulaire NGC 5866 ; elle ne recompte pas M101.',
}
NOMS = {
    1: ('Nébuleuse du Crabe', 'Crab Nebula'), 6: ('Amas du Papillon', 'Butterfly Cluster'),
    7: ('Amas de Ptolémée', 'Ptolemy’s Cluster'), 8: ('Nébuleuse de la Lagune', 'Lagoon Nebula'),
    11: ('Amas du Canard sauvage', 'Wild Duck Cluster'), 13: ('Grand Amas d’Hercule', 'Great Hercules Cluster'),
    16: ('Nébuleuse de l’Aigle', 'Eagle Nebula'), 17: ('Nébuleuse Oméga', 'Omega Nebula', 'nébuleuse du Cygne', 'Swan Nebula'),
    20: ('Nébuleuse Trifide', 'Trifid Nebula'), 24: ('Nuage stellaire du Sagittaire', 'Small Sagittarius Star Cloud'),
    27: ('Nébuleuse de l’Haltère', 'Dumbbell Nebula'), 31: ('Galaxie d’Andromède', 'Andromeda Galaxy'),
    33: ('Galaxie du Triangle', 'Triangulum Galaxy'), 40: ('Winnecke 4', 'Winnecke 4 double star'),
    42: ('Nébuleuse d’Orion', 'Orion Nebula'), 43: ('Nébuleuse de Mairan', 'De Mairan’s Nebula'),
    44: ('Amas de la Crèche', 'Beehive Cluster', 'amas de la Ruche', 'amas Praesepe'),
    45: ('Amas des Pléiades', 'Pleiades star cluster', 'amas M45'),
    51: ('Galaxie du Tourbillon', 'Whirlpool Galaxy'), 57: ('Anneau de la Lyre', 'Ring Nebula', 'nébuleuse annulaire de la Lyre'),
    63: ('Galaxie du Tournesol', 'Sunflower Galaxy'), 64: ('Galaxie de l’Œil noir', 'Black Eye Galaxy', 'galaxie de l’œil noir', 'galaxie de l’oeil noir'),
    76: ('Nébuleuse de la Petite Haltère', 'Little Dumbbell Nebula'), 81: ('Galaxie de Bode', 'Bode’s Galaxy'),
    82: ('Galaxie du Cigare', 'Cigar Galaxy'), 97: ('Nébuleuse du Hibou', 'Owl Nebula'),
    101: ('Galaxie du Moulinet', 'Pinwheel Galaxy'), 104: ('Galaxie du Sombrero', 'Sombrero Galaxy'),
}


def features(folder, file):
    return json.loads((folder/f'{file}.json').read_text(encoding='utf-8'))['features']


def vector(pos):
    a, d = map(radians, pos)
    return cos(a)*cos(d), sin(a)*cos(d), sin(d)


def dot(a, b):
    return sum(v*w for v, w in zip(a, b))


def center_of(points):
    x, y, z = (sum(axis) for axis in zip(*map(vector, points)))
    return degrees(atan2(y, x)), degrees(atan2(z, hypot(x, y)))


def project(origin):
    """Azimuthal equidistant, north up and east left. True radial scale at centre."""
    a, d = map(radians, origin)
    east = (-sin(a), cos(a), 0)
    north = (-sin(d)*cos(a), -sin(d)*sin(a), cos(d))
    forward = vector(origin)

    def at(v):
        e, n, f = dot(v, east), dot(v, north), dot(v, forward)
        r = hypot(e, n)
        # Only the near hemisphere is needed for these local fields.
        if f < 0:
            return None
        ratio = degrees(atan2(r, f))/r if r else 180/pi
        return -e*ratio, -n*ratio

    return at


def ra(lon):
    s = round((lon % 360)*240) % 86400
    return f'{s//3600:02}h {s//60%60:02}m {s%60:02}s'


def dec(lat):
    a = round(abs(lat)*60)
    return f'{"−" if lat < 0 else "+"}{a//60:02}° {a%60:02}′'


def stars_in(stars, projection, x, y, scale, max_count):
    px, py, w, h = PLOT
    found = []
    for point, mag, bv in stars:
        tup = projection(point)
        if tup is None:
            continue
        u, v = x+scale*tup[0], y+scale*tup[1]
        if px+5 <= u <= px+w-5 and py+5 <= v <= py+h-5:
            found.append((u, v, mag, bv))
    return found[:max_count]


def points(sky):
    return ''.join(circle(x, y, max(.85, min(3.8, 3.6-.46*mag)),
           (GOLD if bv > .7 else '#abd9ff') if mag < 3.7 else '#83a9cd' if mag < 5.3 else '#6285aa')
           for x, y, mag, bv in reversed(sky))


def scale_bar(scale):
    value = min((.5, 1, 2, 3, 5, 10, 15, 20, 30, 45), key=lambda n: abs(n*scale-37))
    x, y, w, h = PLOT
    a, b = x+11, y+h-13
    end = a+value*scale
    return (line(a, b, end, b, MUTED, 1.4)+line(a, b-2.5, a, b+2.5, MUTED, 1.2)+line(end, b-2.5, end, b+2.5, MUTED, 1.2)
            + text((a+end)/2, b-5, f'{value:g}°'.replace('.', ','), 9, MUTED, anchor='middle')
            + text(x+w-9, y+h-9, 'N ↑ · E ←', 9, MUTED, anchor='end'))


def constellation_catalogue(folder, stars):
    names, polygons, strokes = defaultdict(list), defaultdict(list), defaultdict(list)
    for f in features(folder, 'constellations'):
        names[f['id']].append(f)
    for f in features(folder, 'constellations.bounds'):
        polygons[f['id']].extend(f['geometry']['coordinates'])
    for f in features(folder, 'constellations.lines'):
        strokes[f['id']].extend(f['geometry']['coordinates'])
    assert set(names) == set(polygons) == set(strokes) == set(ARTICLES)
    assert [k for k,v in names.items() if len(v) != 1] == ['Ser']
    assert len(polygons['Ser']) == 2 == len(strokes['Ser'])

    px, py, w, h = PLOT
    out = []
    for i, records in names.items():
        name_like = ARTICLES[i]
        name = re.sub('^(?:de la |des |du |de |d’|de l’)', '', name_like)
        # Remove the apostrophe article before the shorter `de` alternative.
        if name.startswith('l’'):
            name = name[2:]
        name = name[0].upper()+name[1:]
        data = records[0]['properties']
        latin = data['la']
        en = NOM_EN.get(i, ' '.join(data['en'].split()))
        bounds, nodes = polygons[i], strokes[i]
        origin = center_of([p for g in bounds for p in g[:-1]])
        at = project(origin)
        projected = [at(vector(p)) for g in [*bounds, *nodes] for p in g]
        assert None not in projected, i
        xs, ys = zip(*projected)
        scale = min((w-26)/(max(xs)-min(xs)), (h-27)/(max(ys)-min(ys)))
        x, y = px+(w-(min(xs)+max(xs))*scale)/2, py+(h-4-(min(ys)+max(ys))*scale)/2

        def screen(group):
            return [(x+scale*a, y+scale*b) for a,b in (at(vector(p)) for p in group)]

        outlines = [screen(g) for g in bounds]
        joined = [screen(g) for g in nodes]
        sky = stars_in(stars, at, x, y, scale, 115)
        art = dot_grid()+''.join(path(g, '#5babc6', 1.35, '#284a62', True, True) for g in outlines)
        art += points(sky)+''.join(path(g, MINT, 1.8) for g in joined)
        # Mark the vertices of the traditional figure, from the upstream star positions.
        labelled = {(round(a,1),round(b,1)) for g in joined for a,b in g}
        art += ''.join(circle(a, b, 2.05, MINT) for a,b in sorted(labelled))
        art += scale_bar(scale)
        ref = origin if i == 'Ser' else records[0]['geometry']['coordinates']
        note = sidebar('REPÈRE J2000', [('Nom latin', latin), ('Ascension droite', ra(ref[0])), ('Déclinaison', dec(ref[1]))], MINT)
        foot = 'Limite IAU en pointillés · liaisons conventionnelles'
        description = f'Carte locale J2000 de la constellation {name_like} ({latin}). Le contour en pointillés représente sa limite simplifiée ; les traits clairs relient des étoiles de la figure conventionnelle.'
        if i == 'Ser':
            for polygon, tag in zip(outlines, ('Tête', 'Queue')):
                lo, hi = min(a for a,_ in polygon), max(a for a,_ in polygon)
                art += text((lo+hi)/2, min(py+h-24, max(b for _,b in polygon)+10), tag, 10.5, INK, anchor='middle')
            foot = 'Une constellation · deux régions séparées'
            description += ' La Tête (Serpens Caput) et la Queue (Serpens Cauda) forment une seule constellation.'
        alias = [f'constellation {name_like}', f'constellation {name}', f'constellation {latin}',
                 f'constellation {"of " + latin}', f'{latin} constellation', f'{en} constellation',
                 f'constellation of {en}', *EXTRAS.get(i, [])]
        gestures = [step('contour|limite|frontière|boundary|border', PLOT, 'limites de la constellation|limite iau|constellation boundary', max(outlines, key=len)),
                    step('étoiles|figure|liaisons|stars|star pattern', PLOT, 'figure étoilée|étoiles de la figure|connected stars', max(joined, key=len)),
                    step('ascension droite|déclinaison|coordonnées|right ascension|declination', INFO,
                         'repère j2000|coordonnées équatoriales|equatorial coordinates')]
        if i == 'Ser':
            gestures.extend(step(f'{fr}|{la}|{en}', region(shape), f'{la}|{fr} du serpent')
                for fr,la,en,shape in zip(('tête', 'queue'), ('serpens caput','serpens cauda'), ('serpent head','serpent tail'), outlines))
        out.append(fiche('ciel-constellation-'+i.lower(), name, description, alias, gestures,
                        board(f'CONSTELLATION  /  {i.upper()}', name, art, note, foot, MINT)))
    return out


def messier_catalogue(folder, stars):
    px, py, w, h = PLOT
    x, y = px+w/2, py+h/2-3
    catalogue = sorted(features(folder, 'messier'), key=lambda f: int(f['id'][1:]))
    assert [f['id'] for f in catalogue] == [f'M{i}' for i in range(1,111)]
    assert len({tuple(f['geometry']['coordinates']) for f in catalogue}) == 110
    out = []
    for feature in catalogue:
        tag, data = feature['id'], feature['properties']
        number = int(tag[1:])
        desig = data['desig']
        origin = feature['geometry']['coordinates']
        at = project(origin)
        # Widen a sparse view until several *catalogue* stars are visible. No random stars.
        for span in (6, 8, 10, 13, 17, 22):
            scale = w/span
            sky = stars_in(stars, at, x, y, scale, 80)
            if len(sky) >= 10:
                break
        assert len(sky) >= 10, (tag, len(sky))
        accent = AQUA if data['type'] in {'s', 'e', 'i'} else LILAC if data['type'] in {'sfr', 'pn', 'snr', 'rn'} else GOLD
        kind, quali_fr, quali_en = TYPE_SPECIAL.get(number) or TYPES[data['type']]
        aliases = NOMS.get(number, ())
        name = tag+(f' · {aliases[0]}' if aliases else ' · NGC 5866' if number == 102 else f' · {desig}' if desig else '')
        expr = [f'Messier {number}', f'Messier M{number}', f'Messier M {number}', f'{tag} du catalogue Messier',
                f'{quali_fr} {tag}', f'{tag} {quali_en}', *aliases]
        if re.fullmatch(r'(NGC|IC) \d+', desig):
            expr += [desig, desig.replace(' ', '')]
        # L'ellipse ne prétend pas reproduire la morphologie d'un objet : il s'agit d'un viseur.
        mark = circle(x, y, 9.5, 'none', accent, 1.8)+circle(x, y, 2.1, accent)
        mark += ''.join(line(x+i*a, y+j*a, x+i*b, y+j*b, accent, 1.5)
                        for i,j in ((1,0),(-1,0),(0,1),(0,-1)) for a,b in ((13,21),))
        art = dot_grid()+points(sky)+mark+scale_bar(scale)
        # Angle lu du catalogue, pas une estimation à partir de l'image. Le champ est en degrés.
        dim = ' × '.join(data['dim'].split('x'))+'′' if data['dim'] else None
        depth = f'Étendue ≈ {dim}.' if dim else ''
        if number in SPECIAL:
            description = SPECIAL[number]
        else:
            description = f'{tag}'+(f' ({desig})' if desig else '')+f' : {kind.lower()} du catalogue de Messier.'
        description += f' Champ d’étoiles J2000 centré sur l’entrée (AD {ra(origin[0])}, déc. {dec(origin[1])}). Le viseur indique la position, pas la taille ou la forme de l’objet.'
        if depth:
            description += f' {depth.replace("≈", "cataloguée environ :")}'
        note = sidebar('CENTRE J2000', [('Ascension droite', ra(origin[0])), ('Déclinaison', dec(origin[1])), ('Type', kind)], accent)
        foot = f'Carte de repérage · {depth[:-1]}' if depth else 'Carte de repérage · pas une photographie'
        if number == 102:
            foot = 'M102 → NGC 5866 : identification par convention'
        steps = [step('champ|étoiles|champ stellaire|star field', PLOT, 'champ stellaire|étoiles de repère|guide stars'),
                 step('centre|repère|viseur|objet|target', [round(x)-25,round(y)-25,50,50], 'au centre du champ|repère messier|center of the field'),
                 step('coordonnées|ascension droite|déclinaison|right ascension|declination', INFO,
                      'coordonnées équatoriales|position j2000|equatorial coordinates')]
        out.append(fiche(f'ciel-messier-{number:03}', name, description, expr, steps,
                        board(f'CATALOGUE MESSIER  /  {number:03}'+('  /  CONVENTION' if number == 102 else ''), name, art, note, foot, accent)))
    return out


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument('sources', type=Path, help='dossier sources/ciel')
    p.add_argument('--out', type=Path, default=Path('collections'))
    args = p.parse_args()
    stars = sorted(((vector(f['geometry']['coordinates']), float(f['properties']['mag']), float(f['properties']['bv'] or 0))
                    for f in features(args.sources, 'stars.6')), key=lambda t: t[1])
    assert len(stars) == 5044
    write(args.out, 'constellations', constellation_catalogue(args.sources, stars), 88)
    write(args.out, 'messier', messier_catalogue(args.sources, stars), 110)


if __name__ == '__main__':
    main()

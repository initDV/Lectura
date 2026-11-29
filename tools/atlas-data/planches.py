"""Primitives SVG communes : sous-ensemble lisible par Chromium et Svg.java."""
import json
import math
import re
import unicodedata
from html import escape

INK, SOFT, MUTED = '#edf7ff', '#b5cbe3', '#8fadc9'
PANEL, FIELD, EDGE, GRID = '#101e31', '#11263d', '#426381', '#213a55'
MINT, AQUA, GOLD, LILAC, ROSE = '#8bf2d5', '#80d9ff', '#ffda9d', '#cbb6ff', '#ffafd6'
PLOT = (24, 59, 250, 145)
INFO = (284, 59, 112, 145)


def num(n):
    if abs(n) < .05:
        return '0'
    return f'{n:.1f}'.rstrip('0').rstrip('.')


def rect(x, y, w, h, fill, stroke='none', r=0):
    return f'<rect x="{num(x)}" y="{num(y)}" width="{num(w)}" height="{num(h)}" rx="{num(r)}" fill="{fill}" stroke="{stroke}"/>'


def circle(x, y, r, fill, stroke='none', width=1):
    return f'<circle cx="{num(x)}" cy="{num(y)}" r="{num(r)}" fill="{fill}" stroke="{stroke}" stroke-width="{num(width)}"/>'


def line(x, y, X, Y, stroke=SOFT, width=1.2, dashed=False):
    dashes = ' stroke-dasharray="3 4"' if dashed else ''
    return f'<line x1="{num(x)}" y1="{num(y)}" x2="{num(X)}" y2="{num(Y)}" stroke="{stroke}" stroke-width="{num(width)}"{dashes}/>'


def path(points, stroke=MINT, width=1.8, fill='none', closed=False, dashed=False):
    assert len(points) >= 2
    dashes = ' stroke-dasharray="4 3"' if dashed else ''
    coordinates = ' '.join(f'{num(x)} {num(y)}' for x, y in points)
    return f'<path d="M{coordinates}{"Z" if closed else ""}" fill="{fill}" stroke="{stroke}" stroke-width="{num(width)}"{dashes}/>'


def text(x, y, value, size=13, color=INK, *, max_width=None, anchor='start', weight=550):
    if max_width:
        # The native renderer uses system Sans; don't depend on fonts installed on the host.
        factors = {' ': .32, 'I': .37, 'M': .89, 'W': .94, 'm': .85, 'w': .78, 'i': .28, 'l': .28, 'j': .30, 't': .40}
        units = sum(factors.get(c, .66 if c.isupper() else .56) for c in value)
        size = min(size, max_width / max(.01, units))
    return (f'<text x="{num(x)}" y="{num(y)}" text-anchor="{anchor}" font-family="sans-serif" '
            f'font-size="{num(size)}" font-weight="{weight}" fill="{color}">{escape(value)}</text>')


def dot_grid():
    x, y, w, h = PLOT
    return ''.join(circle(x+i*w/10, y+j*h/6, .75, GRID) for i in range(1, 10) for j in range(1, 6))


def sidebar(tag, lines, color):
    result = text(296, 78, tag, 10, color, max_width=90, weight=720)
    for index, (label, value) in enumerate(lines):
        y = 101+35*index
        result += text(296, y, label, 10, MUTED, max_width=88)
        result += text(296, y+16, value, 14.5, INK, max_width=88, weight=680)
        if index < len(lines)-1:
            result += line(296, y+23, 384, y+23, GRID, .8)
    return result


def board(section, title, art, note, footer, color=MINT):
    frame = (rect(9, 9, 402, 230, PANEL, EDGE, 14) + rect(*PLOT, FIELD, EDGE, 7) + rect(*INFO, FIELD, EDGE, 7)
             + rect(25, 19, 11, 5, color, r=2) + text(43, 25, section, 10.5, color, max_width=351, weight=710)
             + text(24, 47, title, 21, INK, max_width=371, weight=720) + line(24, 213, 396, 213, EDGE, .8)
             + text(24, 229, footer, 11.8, SOFT, max_width=370))
    return ('<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 420 248"><g stroke-linecap="round" stroke-linejoin="round">'
            + frame + '<g id="diagramme">' + art + '</g>' + note + '</g></svg>')


def points_trace(points):
    distinct = []
    for x, y in points:
        p = [round(x, 1), round(y, 1)]
        if not distinct or distinct[-1] != p:
            distinct.append(p)
    return [v for p in distinct for v in p] if len(distinct) > 1 else None


def region(points, pad=6):
    x, y, w, h = PLOT
    left, right = max(x, math.floor(min(a for a,_ in points)-pad)), min(x+w, math.ceil(max(a for a,_ in points)+pad))
    top, bottom = max(y, math.floor(min(b for _,b in points)-pad)), min(y+h, math.ceil(max(b for _,b in points)+pad))
    assert left < right and top < bottom
    return [left, top, right-left, bottom-top]


def step(words, zone, follow, trace=None):
    return dict(mots=words, zone=list(zone), suite=follow, trajet=points_trace(trace) if trace else None)


def key(s):
    folded = ''.join(c for c in unicodedata.normalize('NFD', s.lower()) if not unicodedata.category(c).startswith('M'))
    return ' '.join(re.findall(r'[^\W_]+', folded))


def unique(expressions):
    result = {}
    for s in expressions:
        if s:
            result.setdefault(key(s), s)
    return list(result.values())


def fiche(ident, name, description, expressions, gestures, svg):
    return dict(id=ident, nom=name, description=description, expressions=unique(expressions), rappels=[], scenario=gestures, svg=svg)


def write(out, name, fiches, count):
    assert len(fiches) == count and len({f['id'] for f in fiches}) == count, (name, len(fiches))
    out.mkdir(parents=True, exist_ok=True)
    (out/f'{name}.json').write_text('[\n'+',\n'.join('  '+json.dumps(f, ensure_ascii=False, separators=(',', ':')) for f in fiches)+'\n]\n', encoding='utf-8')
    print(f'{name} : {count} fiches')

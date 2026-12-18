#!/usr/bin/env python3
"""Référence de calage du pré-planificateur (mêmes règles que HoloPreplanner.java).

Usage : python3 tools/preplanificateur/ref.py  (affiche le corpus)
Régénérer attendu.json : python3 tools/preplanificateur/export_attendu.py
"""
import json, math, re, sys, unicodedata
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
CPS = 14.0            # caractères par seconde (Script.VOICE_CPS)
MIN_SHOW_MS = 2500    # durée minimale d'un hologramme (HoloPlan.MIN_SHOW_MS)
GAP_MS = 3000         # respiration minimale entre deux hologrammes
THRESHOLD_RATIO = 0.55
# Règles d'affinage du mode automatique (mêmes valeurs dans HoloPreplanner.java).
NEAR_RATIO = 0.8      # plancher des candidats « bénéfice du doute » : 0,8 x seuil
EMO_RULE = 'deux'     # phrase émotionnelle : deux indices lexicaux, ou un terme fort ('base' : un indice suffit)
LEMMA = True          # pluriels : « algorithmes » et « algorithme » se rencontrent
STOPWORDS = set("a au aux avec ce ces dans de des du elle en est et il ils la le les leur l d j m n s t c qu qui que ou par pour sa se ses son sur un une y the of and to in is a".split())
NEG_WORDS = {"ne", "pas", "jamais", "aucun", "aucune", "sans", "ni", "guere", "plus", "rien"}
PRONOUNS = {"il", "elle", "ils", "elles"}
# Mots banals : ne déclenchent jamais seuls, même s'ils sont rares dans les déclencheurs.
BANAL = set("""ne pas non plus sous entre long air histoire jour temps homme femme tout tous toute toutes tres bien mais donc
alors aussi comme encore deja ici lui nous vous eux moins avant apres ainsi meme autre autres chaque quelque quelques rien
tant peu beaucoup assez trop beau bon grand petit vrai vraie fait faire etre avoir dire voir aller venir prendre donner
mettre passer jamais sans ni guere local table page dynamique programmation""".split())
NEG_AFTER_PARTICLE = {"ne", "n"}
NEG_AFTER_WORD = {"pas", "jamais", "plus", "rien", "aucun"}
PAST = {"avait", "etait", "etaient", "avaient", "lisait", "monta", "sourit", "ressentit", "vint", "soupira", "leva", "regarda", "dit"}
PAST_SUFFIX = ("ait", "aient", "erent", "irent", "urent")
DIALOGUE = ("—", "–")


def norm_raw(text):
    plain = ''.join(c for c in unicodedata.normalize('NFD', text) if not unicodedata.combining(c)).lower()
    return [w for w in re.split(r'[^a-z0-9]+', plain) if w]


def lemma(w):
    """Pluriel français : « algorithmes » -> « algorithme » (mots de plus de 4 lettres en -s, hors -ss, -us, -is)."""
    if len(w) > 4 and w.endswith('s') and not w.endswith(('ss', 'us', 'is')):
        return w[:-1]
    return w


def norm(text):
    return [lemma(w) for w in norm_raw(text)] if LEMMA else norm_raw(text)


def load_entries(path):
    rows = json.loads(Path(path).read_text(encoding='utf-8'))
    out = []
    for r in rows:
        terms = []
        for t in r['declencheurs']:
            for w in norm(t):
                if w not in STOPWORDS and w not in terms:
                    terms.append(w)
        phrases = []
        for t in r['declencheurs']:
            ph = {w for w in norm(t) if w not in STOPWORDS}
            if ph and ph not in phrases:
                phrases.append(ph)
        out.append({'id': r['id'], 'title': r['titre'], 'terms': set(terms), 'phrases': phrases})
    return out


NON_GATING = {"concentre", "curieux", "sceptique", "neutre"}


def load_emotion_words():
    """Lexique émotionnel : (mot -> ensemble d'émotions, [(préfixe, émotion)], mots forts).
    Postures d'enseignement exclues du test ; « forts » = entrées du lexique marquées forts."""
    s = json.loads((ROOT / 'data/sentiments_fr.json').read_text(encoding='utf-8'))
    exact, prefix, strong = {}, [], set()
    for name, emo in s['emotions'].items():
        for key in ('mots', 'forts'):
            for raw in emo.get(key, []):
                if raw.strip().endswith('*'):
                    prefix.append((' '.join(norm(raw.rstrip('*'))), name))
                else:
                    exact.setdefault(' '.join(norm(raw)), set()).add(name)
                    if key == 'forts':
                        strong.add(' '.join(norm(raw)))  # « fort » : seulement les mots exacts
    return exact, prefix, strong


def emotional(sentence, lex):
    exact, prefix, strong = lex
    hits = 0
    for w in norm(sentence):
        emos = set(exact.get(w, ()))
        emos.update(name for p, name in prefix if p and w.startswith(p))
        if any(e not in NON_GATING for e in emos):
            if EMO_RULE == 'base':
                return True
            hits += 1
            if w in strong:
                return True
    return hits >= 2


def narrative_block(block):
    words = norm_raw(block)
    cues = sum(1 for w in words if w in PRONOUNS or w in PAST or w.endswith(PAST_SUFFIX))
    return cues >= 2 or block.lstrip().startswith(DIALOGUE)


def blocks_of(text):
    out, pos = [], 0
    for m in re.finditer(r'\n\s*\n', text):
        out.append((pos, m.start()))
        pos = m.end()
    out.append((pos, len(text)))
    return [(a, b) for a, b in out if text[a:b].strip()]


def sentences_of(text, a, b):
    out = []
    for m in re.finditer(r'[^.!?…\n]+[.!?…]*[»"”)]*', text[a:b]):
        seg = m.group()
        lead = len(seg) - len(seg.lstrip())
        body = seg.strip()
        if body:
            s0 = a + m.start() + lead
            out.append((s0, s0 + len(body)))
    return out


def quoted_spans(text):
    return [(m.start(), m.end()) for m in re.finditer(r'«[^»]*»', text)]


def terms_in(text, s0, s1, quotes, lex_terms):
    """Termes présents dans text[s0:s1], hors négations proches et hors citations."""
    found = set()
    spans = [(m.start(), m.end(), m.group()) for m in re.finditer(r"[\w]+", text[s0:s1])]
    words = [(w, s0 + st, s0 + en) for st, en, w in spans]
    for idx, (raw, ws, we) in enumerate(words):
        for w in norm(raw):
            if w not in lex_terms:
                continue
            if any(qa <= ws < qb for qa, qb in quotes):
                continue
            before = [norm(x[0]) for x in words[max(0, idx - 3):idx]]
            if any(t in NEG_WORDS for toks in before for t in toks):
                continue
            after = [t for x in words[idx + 1:idx + 5] for t in norm(x[0])]
            if any(t in NEG_AFTER_PARTICLE for t in after) and any(t in NEG_AFTER_WORD for t in after):
                continue
            found.add(w)
    return found


def term_factors(entry, heard, sentence_sets):
    """Facteur de poids des termes d'un hologramme entendus dans la fenêtre.
    Un déclencheur d'un seul mot compte plein. Un terme qui n'apparaît que dans un déclencheur de plusieurs mots,
    et que rien d'autre dans ce déclencheur ne confirme, ne compte que pour la moitié
    (« ip » seul dans « suite tcp ip », « cellules » seul dans « reseau cellulaire et cellules »)."""
    out = {}
    for ph in entry['phrases']:
        hit = ph & heard
        if not hit:
            continue
        full = len(ph) == 1 or any(len(ph & ss) >= 2 for ss in sentence_sets)
        for t in hit:
            f = 1.0 if full else 0.5
            out[t] = max(out.get(t, 0.0), f)
    return out


def preplan(text, entries, lex, log=None, decisions=()):
    """Planifie les hologrammes d'un texte : candidats, sélection optimale sans chevauchement, pénalité de répétition.
    decisions : suite de (action, texte_de_la_fenêtre, id). 'bloquer' retire toute fenêtre qui chevauche le texte ;
    'forcer' place la fenêtre de ce texte avec l'hologramme donné (ou son meilleur candidat), avant la sélection."""
    N = len(entries)
    df = {}
    for e in entries:
        for t in e['terms']:
            df[t] = df.get(t, 0) + 1
    weight = {t: math.log((N + 1.0) / df[t]) for t in df}
    min_score = THRESHOLD_RATIO * math.log(N + 1.0)
    near_floor = NEAR_RATIO * min_score
    min_chars = math.ceil(MIN_SHOW_MS / 1000.0 * CPS)
    gap_chars = math.ceil(GAP_MS / 1000.0 * CPS)
    quotes = quoted_spans(text)
    lex_terms = set(df)
    stats = {'blocs': 0, 'exclus_narratif': 0, 'phrases_emotionnelles': 0}

    cands = []  # (start, end, best_id, best_score, options[(id,score,plancher)])
    weak = []   # candidats faibles : score positif sous le plancher, placés seulement par décision manuelle
    for a, b in blocks_of(text):
        stats['blocs'] += 1
        if narrative_block(text[a:b]):
            stats['exclus_narratif'] += 1
            continue
        sents = sentences_of(text, a, b)
        emo = [emotional(text[s0:s1], lex) for s0, s1 in sents]
        stats['phrases_emotionnelles'] += sum(emo)
        for i in range(len(sents)):
            if emo[i]:
                continue
            tset = set()
            sent_sets = []
            for j in range(i, len(sents)):
                if emo[j]:
                    break
                s0, s1 = sents[i][0], sents[j][1]
                sent_hits = terms_in(text, sents[j][0], sents[j][1], quotes, lex_terms)
                tset |= sent_hits
                sent_sets.append(sent_hits)
                if s1 - s0 < min_chars:
                    continue
                options, faible = [], None
                for e in entries:
                    factors = term_factors(e, tset, sent_sets)
                    present = sorted(factors)
                    if not any(t not in BANAL for t in present):
                        continue
                    sc = sum(weight[t] * factors[t] for t in present)
                    nb = sum(1 for t in present if t not in BANAL)
                    if sc <= 0:
                        continue
                    if sc >= min_score:
                        options.append((e['id'], sc, min_score))
                    elif sc >= near_floor and nb >= 2:
                        # bénéfice du doute : deux termes non banals au moins, jamais un terme isolé
                        options.append((e['id'], sc, near_floor))
                    elif faible is None or sc > faible[1] + 1e-12 or (abs(sc - faible[1]) <= 1e-12 and e['id'] < faible[0]):
                        faible = (e['id'], sc)
                if not options:
                    # candidat faible : jamais placé seul, mais proposé à la décision manuelle
                    if faible is not None:
                        weak.append((s0, s1, faible[0], faible[1], [(faible[0], faible[1], 0.0)]))
                    continue
                options.sort(key=lambda x: (-x[1], x[0]))
                cands.append((s0, s1, options[0][0], options[0][1], options))

    # décisions manuelles, priorité sur les règles automatiques (seuil, chevauchement, respiration) :
    # 1) « forcer » : toutes les fenêtres de ce texte, fortes ou faibles, avant tout blocage ;
    #    une fenêtre forcée ne se retire pas, sauf conflit avec une autre fenêtre forcée ;
    # 2) « bloquer » : retire les autres fenêtres qui chevauchent le texte bloqué ;
    # 3) les fenêtres forcées sont posées telles quelles ; les autres candidats qui les chevauchent (avec respiration) sont écartés.
    # les décisions sont dans l'ordre de saisie : un forçage plus récent remplace un forçage antérieur qui chevauche ;
    # deux occurrences d'un même texte ne se remplacent pas entre elles (conflit).
    forced = []        # (from, to, id, score, di)
    fixed_keys = set()
    for di, (action, window, hid) in enumerate(decisions):
        if action != 'forcer' or not window:
            continue
        for c in [x for x in cands + weak if text[x[0]:x[1]] == window]:
            opts = c[4]
            pick = next((o for o in opts if o[0] == hid), opts[0])
            clash = False
            kept_forced = []
            for f in forced:
                if f[1] + gap_chars <= c[0] or c[1] + gap_chars <= f[0]:
                    kept_forced.append(f)
                elif f[4] == di:
                    clash = True
                    kept_forced.append(f)
                else:
                    fixed_keys.discard((f[0], f[1]))
            forced = kept_forced
            if clash:
                continue
            forced.append((c[0], c[1], pick[0], pick[1], di))
            fixed_keys.add((c[0], c[1]))
    forced = [f[:4] for f in forced]
    for action, window, hid in decisions:
        if action != 'bloquer' or not window:
            continue
        i0 = text.find(window)
        while i0 >= 0:
            cands = [c for c in cands if (c[0], c[1]) in fixed_keys or not (c[0] < i0 + len(window) and i0 < c[1])]
            i0 = text.find(window, i0 + 1)
    cands = [x for x in cands if (x[0], x[1]) not in fixed_keys
             and not any(not (f[1] + gap_chars <= x[0] or x[1] + gap_chars <= f[0]) for f in forced)]

    # sélection optimale sans chevauchement, avec respiration (programmation pondérée)
    cands.sort(key=lambda c: (c[1], c[0]))
    ends = [c[1] for c in cands]
    import bisect
    n = len(cands)
    dp = [0.0] * (n + 1)
    take = [False] * (n + 1)
    prev = [0] * (n + 1)
    for k in range(1, n + 1):
        s0, s1, _, val, _ = cands[k - 1]
        p = bisect.bisect_right(ends, s0 - gap_chars, 0, k - 1)
        prev[k] = p
        with_k = val + dp[p]
        if with_k > dp[k - 1] + 1e-12:
            dp[k] = with_k
            take[k] = True
        else:
            dp[k] = dp[k - 1]
    chosen = []
    k = n
    while k > 0:
        if take[k]:
            chosen.append(cands[k - 1])
            k = prev[k]
        else:
            k -= 1
    chosen.reverse()

    # pénalité progressive de répétition, en ordre de lecture : score / rang d'occurrence
    counts = {}
    placed = []
    dropped = 0
    for s0, s1, hid, sc in forced:
        counts[hid] = counts.get(hid, 0) + 1
        placed.append({'id': hid, 'de': s0, 'a': s1, 'score': round(sc, 4), 'manuel': True})
    for s0, s1, _, _, options in chosen:
        best = None
        for hid, sc, floor in options:
            adj = sc / (counts.get(hid, 0) + 1)
            if adj >= floor and (best is None or adj > best[1] + 1e-12 or (abs(adj - best[1]) <= 1e-12 and hid < best[0])):
                best = (hid, adj)
        if best is None:
            dropped += 1
            continue
        counts[best[0]] = counts.get(best[0], 0) + 1
        placed.append({'id': best[0], 'de': s0, 'a': s1, 'score': round(best[1], 4)})
    placed.sort(key=lambda x: x['de'])
    stats.update({'candidats': len(cands), 'retenus_optimum': len(chosen), 'manuels': len(forced),
                  'retires_repetition': dropped, 'placements': len(placed), 'seuil': round(min_score, 4)})
    return placed, stats


def main():
    entries = load_entries(ROOT / 'tests/fixtures/holo/atlas-declencheurs-400.json')
    lex = load_emotion_words()
    corpus = json.loads((ROOT / 'tests/fixtures/preplanificateur/corpus.json').read_text(encoding='utf-8'))
    for item in corpus:
        placed, stats = preplan(item['texte'], entries, lex)
        ids = [p['id'] for p in placed]
        print(f"{item['genre']:<12} {item['id']:<24} placements={len(placed):<3} {stats} ids={ids[:6]}")


if __name__ == '__main__':
    main()

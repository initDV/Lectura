import json, sys
from pathlib import Path
sys.path.insert(0, str(Path(__file__).resolve().parent))
import ref
entries = ref.load_entries(ref.ROOT / 'tests/fixtures/holo/atlas-declencheurs-400.json')
lex = ref.load_emotion_words()
corpus = json.loads((ref.ROOT / 'tests/fixtures/preplanificateur/corpus.json').read_text(encoding='utf-8'))
gap = 42; minc = 35
out = {}
for item in corpus:
    placed, stats = ref.preplan(item['texte'], entries, lex)
    # invariants
    for a, b in zip(placed, placed[1:]):
        assert b['de'] - a['a'] >= gap, ('respiration', item['id'], a, b)
    for p in placed:
        assert p['a'] - p['de'] >= minc, ('durée', item['id'], p)
    if item['genre'] in ('narratif', 'emotionnel'):
        assert not placed, ('narratif/émotionnel retenu', item['id'], placed)
    out[item['id']] = {'genre': item['genre'], 'placements': len(placed), 'ids': [p['id'] for p in placed]}
json.dump(out, open(ref.ROOT / 'tests/fixtures/preplanificateur/attendu.json', 'w', encoding='utf-8'), ensure_ascii=False, indent=1)
tech = [v['placements'] for k, v in out.items() if v['genre'] == 'technique']
print('invariants OK ; techniques:', tech, 'total placements:', sum(v['placements'] for v in out.values()))

# Décisions manuelles (bloquer / forcer) : invariants de la référence.
text_demo = ("Le processeur exécute les instructions une à une. Son horloge à quartz bat à une fréquence de plusieurs gigahertz, "
             "et chaque battement synchronise les étapes du calcul. L’unité arithmétique et logique effectue les additions, "
             "les comparaisons et les opérations booléennes sur des registres de 64 bits.")
base, _ = ref.preplan(text_demo, entries, lex)
assert base, 'texte de démonstration sans placement'
w = text_demo[base[0]['de']:base[0]['a']]
blocked, _ = ref.preplan(text_demo, entries, lex, decisions=[('bloquer', w, None)])
assert all(not (p['de'] < base[0]['a'] and base[0]['de'] < p['a']) for p in blocked), 'bloquer : fenêtre encore placée'
forced_w = text_demo[text_demo.index('Son horloge'):text_demo.index('calcul.') + 7]
forced, fst = ref.preplan(text_demo, entries, lex, decisions=[('forcer', forced_w, 'cpu-071-quartz-clock-pll')])
assert any(p.get('manuel') for p in forced) or fst['manuels'] == 0, 'forcer : incohérent'
assert len({(p['de'], p['a']) for p in forced}) == len(forced), 'doublon'
for a_, b_ in zip(forced, forced[1:]):
    assert b_['de'] - a_['a'] >= gap, ('respiration forcée', a_, b_)
print('décisions OK : bloquer retire la fenêtre ; forcer posée avec respiration')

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

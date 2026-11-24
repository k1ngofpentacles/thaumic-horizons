"""Builds assets/thaumichorizons/lang/en_us.json. Original text (LGPL) comes from tools/original/en_US.lang through o();
port-only strings are literals. Run from the module root (via gen_all.py, last)."""
import json, os
NS = 'thaumichorizons'
old = {}
for line in open('tools/original/en_US.lang', encoding='utf-8'):
    line = line.rstrip('\r\n')
    if '=' in line and not line.startswith('#'):
        k, v = line.split('=', 1); old[k.strip()] = v
def o(k): return old[k]
L = {}
L[f'research_category.{NS}.horizons'] = o('tc.research_category.ThaumicHorizons')
L[f'itemGroup.{NS}'] = o('itemGroup.thaumichorizons')
# Corpus text, identical to Forbidden Magic's (the fallback aspect shows these when Forbidden Magic is absent)
L['aspect.forbiddenmagic.corpus'] = 'Corpus'
L['aspect.forbiddenmagic.corpus.desc'] = 'Flesh'
L['aspect.forbiddenmagic.corpus.help'] = 'Flesh, Body'

# (id, original key, stage_0 original page keys, stage_1 text)
R = [
    ('alcheponics', 'alcheponics', ['alcheponics1'], 'alcheponics2'),
    ('alch_incubation', 'alchIncubation', ['alchIncubation1'],
     'Dropped into a crucible with warmth and raw life, an egg becomes an Incubated Egg. Thrown, it hatches at once into a chick.'),
    ('meat_growth', 'meatGrowth', ['meatGrowth1'],
     'A crucible duplicates raw pork, beef and chicken: two of the same come out for the one put in.'),
    ('flesh_leather', 'fleshLeather', ['fleshLeather1'],
     'Raw beef or pork becomes leather in the crucible; rotten flesh needs a little Ordo as well.'),
    ('incarnation_vat', 'incarnationVat', ['incarnationVat1'], 'incarnationVat2'),   # stub in cycle 1: only the nutrients recipe
]
for rid, orig, pages, s1 in R:
    L[f'research.{NS}.{rid}.title'] = o(f'tc.research_name.{orig}')
    L[f'research.{NS}.{rid}.stage_0'] = '<BR>'.join(o(p) for p in pages)
    L[f'research.{NS}.{rid}.stage_1'] = o(s1) if s1 in old else s1

L[f'item.{NS}.nutrients'] = o('item.nutrients.name')
L[f'item.{NS}.egg_incubated'] = o('item.eggIncubated.name')
L[f'entity.{NS}.incubated_egg'] = o('item.eggIncubated.name')

import sys; sys.path.insert(0, os.path.dirname(os.path.abspath(__file__))); import lang_h1_vat; L.update(lang_h1_vat.LANG)
import lang_h1_ritual; L.update(lang_h1_ritual.LANG)
import lang_h3_species; L.update(lang_h3_species.LANG)

os.makedirs(f'src/main/resources/assets/{NS}/lang', exist_ok=True)
with open(f'src/main/resources/assets/{NS}/lang/en_us.json', 'w', encoding='utf-8') as f:
    json.dump(L, f, indent=2, ensure_ascii=False); f.write('\n')
print('horizons lang done')

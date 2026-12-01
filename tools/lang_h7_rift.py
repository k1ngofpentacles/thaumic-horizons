"""H7-1 lang: the planar rift core (Planar Conduit, Transduction Amplifier, Vortex Attenuator, Planar Vortex) and its four research
entries. Read-modify-write of en_us.json (runs after gen_lang.py via gen_all.py). Original text through o(); port-only strings are
literals. Run from the module root."""
import json
NS = 'thaumichorizons'
PATH = f'src/main/resources/assets/{NS}/lang/en_us.json'
old = {}
for line in open('tools/original/en_US.lang', encoding='utf-8'):
    line = line.rstrip('\r\n')
    if '=' in line and not line.startswith('#'):
        k, v = line.split('=', 1); old[k.strip()] = v
def o(k): return old[k]
L = json.load(open(PATH, encoding='utf-8'))

BR = '<BR>'
# (id, original key, stage_0, stage_1)
R = [
    ('planar_theory', 'planarTheory', o('planarTheory1'),
     o('planarTheory2')),
    ('transduction_amplifier', 'transductionAmplifier', o('transductionAmplifier1'),
     o('transductionAmplifier2') + BR + 'The amplifier works only when fixed to a side of an energized node, one held under a Node Transducer, and given a redstone signal. Amplifiers on all four sides of the node count toward the total. A fourth turns the node into a planar rift about two and a half seconds later.'),
    ('vortex_stabilizer', 'vortexStabilizer', o('vortexStabilizer1'),
     'Place the attenuator with its muzzle facing the node, powered by redstone: the beam reaches ten blocks and stops at the first block in its way. A wand click on a face turns it to point away from that face. Several attenuators may hold one node; the node gets its hunger back when the last beam goes.'),
    ('planar_rift', 'planarRift', o('planarRift1') + BR + o('planarRift2'),
     o('planarRift3') + BR + 'Six attenuators hold a rift stable; with fewer it pulls in everything within fifteen blocks, hurts what touches it and devours soft blocks, and it collapses after about twenty seconds with none. The four amplifiers and anything else within two blocks are eaten when it opens.'),
]
for rid, orig, s0, s1 in R:
    L[f'research.{NS}.{rid}.title'] = o(f'tc.research_name.{orig}')
    L[f'research.{NS}.{rid}.stage_0'] = s0
    L[f'research.{NS}.{rid}.stage_1'] = s1

L[f'item.{NS}.planar_conduit'] = o('item.conduit.name')
L[f'block.{NS}.transduction_amplifier'] = o('tile.ThaumicHorizons_transductionAmplifier.name')
L[f'block.{NS}.vortex_attenuator'] = o('tile.ThaumicHorizons_vortexStabilizer.name')
L[f'block.{NS}.planar_vortex'] = o('tile.ThaumicHorizons_vortex.0.name')
L[f'block.{NS}.planar_vortex_creative'] = o('tile.ThaumicHorizons_vortex.1.name')
L[f'subtitles.{NS}.planar_vortex_hum'] = 'Rift hums'

with open(PATH, 'w', encoding='utf-8') as f:
    json.dump(L, f, indent=2, ensure_ascii=False); f.write('\n')
print('horizons rift lang done')

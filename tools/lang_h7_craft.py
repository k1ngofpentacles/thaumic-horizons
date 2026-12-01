"""H7-5 lang: void putty, Inert Crystal Wand, voidling, the chat warnings and four research entries. Read-modify-write of en_us.json (runs after
lang_h7_gate.py via gen_all.py). Original text through o(). Run from the module root."""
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
R = [
    ('wisp_spawn', 'wispSpawn', o('wispSpawn1'),
     'Salis mundus dropped into a stabilized rift calls up wisps, one to four for each grain, each of an aspect the rift holds. Wisps hunt whatever is near, so it is wise to stand clear. A slain wisp leaves Ethereal Essence of its own aspect.'),
    ('crystal_wand', 'crystalWand', o('crystalWand1'),
     'The inert wand is made at an arcane workbench and then dropped into a stabilized rift. Touching the rift with a wand draws the finished Crystalline Wand back out. It holds 250 vis of every primal aspect, and nothing will ever refill it, neither a node nor a charger.'),
    ('void_putty', 'voidPutty', o('voidPutty1'),
     'Void metal ingots dropped into a stabilized rift become Void Putty, one for each ingot, and a wand touched to the rift draws it out. A single damaged tool, weapon or piece of armor can be crafted with at least one putty and nothing else. It comes out whole, with its enchantments intact. All the putty used in the crafting is consumed.'),
    ('void_golem', 'voidGolem', o('voidGolem1'),
     'Drop golem animation powder into a stabilized rift (throw it yourself: the voidling follows whoever threw it). A voidling takes no seals and never expires, but now and then it stirs; the third warning is the last.'),
]
for rid, orig, s0, s1 in R:
    L[f'research.{NS}.{rid}.title'] = o(f'tc.research_name.{orig}')
    L[f'research.{NS}.{rid}.stage_0'] = s0
    L[f'research.{NS}.{rid}.stage_1'] = s1

L[f'item.{NS}.void_putty'] = o('item.voidPutty.name')
L[f'item.{NS}.inert_crystal_wand'] = o('item.crystalWand.name')
# The host names a wand from its rod and cap id paths; the Crystalline Wand's parts are ours, so they need the keys.
L['wand.thaumaturge.rod.crystal'] = 'Crystalline'
L['wand.thaumaturge.cap.crystal'] = 'Crystal Capped'
L[f'entity.{NS}.voidling'] = 'Voidling'
L[f'block.{NS}.balanced_crystal_cluster'] = 'Balanced Crystal Cluster'
L[f'message.{NS}.golem_warning_1'] = o('thaumichorizons.golemWarning1')
L[f'message.{NS}.golem_warning_2'] = o('thaumichorizons.golemWarning2')
L[f'message.{NS}.golem_warning_3'] = o('thaumichorizons.golemWarning3')

with open(PATH, 'w', encoding='utf-8') as f:
    json.dump(L, f, indent=2, ensure_ascii=False); f.write('\n')
print('horizons craft lang done')

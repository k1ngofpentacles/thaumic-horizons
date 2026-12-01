"""H6-1 lang: the four machines, the Balanced Shard, the five potions. Read-modify-write of en_us.json (runs after gen_lang.py via
gen_all.py). Original text through o(); port-only strings are literals. Run from the module root."""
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

RELAY = 'The dynamo hands its centivis to a Vis Relay linked to it, which must stand within eight blocks.'
# (id, original key, stage_0 key, stage_1)
R = [
    ('vis_dynamo', 'visDynamo', 'visDynamo1',
     'The wand that charges it must have no focus socketed. Used with an empty hand, the dynamo lets you choose which primals it draws. ' + RELAY),
    ('essentia_dynamo', 'essentiaDynamo', 'essentiaDynamo1', o('essentiaDynamo2') + '<BR>Essentia is piped in through its underside. ' + RELAY),
    ('node_monitor', 'nodeMonitor', 'nodeMonitor1',
     'Place it against any block that holds a node. It checks the node every half second or so; an aspect that has been drained to nothing counts too.'),
    ('ethereal_shard', 'etherealShard', 'etherealShard1', o('etherealShard2') + '<BR>It draws its vis from a Vis Relay within eight blocks.'),
]
for rid, orig, s0, s1 in R:
    L[f'research.{NS}.{rid}.title'] = o(f'tc.research_name.{orig}')
    L[f'research.{NS}.{rid}.stage_0'] = o(s0)
    L[f'research.{NS}.{rid}.stage_1'] = s1

L[f'block.{NS}.vis_dynamo'] = o('tile.ThaumicHorizons_visDynamo.name')
L[f'block.{NS}.essentia_dynamo'] = o('tile.ThaumicHorizons_essentiaDynamo.name')
L[f'block.{NS}.node_monitor'] = o('tile.ThaumicHorizons_nodeMonitor.name')
L[f'block.{NS}.ethereal_shard'] = o('tile.ThaumicHorizons_synthNode.name')
L[f'item.{NS}.balanced_shard'] = 'Balanced Shard'
L[f'effect.{NS}.vis_boost'] = o('potion.visboost')
L[f'effect.{NS}.vis_generation'] = o('potion.visregen')
L[f'effect.{NS}.item_vacuum'] = o('potion.vacuum')
L[f'effect.{NS}.static_shock'] = o('potion.shock')
L[f'effect.{NS}.photosynthesis'] = o('potion.synthesis')

with open(PATH, 'w', encoding='utf-8') as f:
    json.dump(L, f, indent=2, ensure_ascii=False); f.write('\n')
print('horizons machines lang done')

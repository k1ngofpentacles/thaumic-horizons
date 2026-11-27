"""Balanced Crystal Cluster (TC4 mixed cluster, blockCrystal meta 6; decided 2026-11-27, docs/design/g1-balanced-cluster-decisions.md Q2-Q4).
Block + item thaumichorizons:balanced_crystal_cluster (class planar/block/BalancedClusterBlock, registered in THPlanarBlocks): blockstate
(vanilla cluster rotations), cross model, item model, loot table (one essentia crystal of each primal), both c:balanced_crystal_clusters tags, item
aspects and the host-style infusion (centre Balanced Shard, components wheat seeds + Salis Mundus, the six primals 10 each + vitreus 10 +
vinculum 5, gate the host's crystal_farmer; mirrors TTRecipeProvider.crystalCluster). The texture, the block model (six crystal prisms, not
a cross) and the item model come from tools/cluster_art.py (look agent). Lang: lang_h7_craft.py."""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

NAME = 'balanced_crystal_cluster'
ROT = {'up': {}, 'down': {'x': 180}, 'north': {'x': 90}, 'south': {'x': 90, 'y': 180}, 'east': {'x': 90, 'y': 90}, 'west': {'x': 90, 'y': 270}}

# ---------------------------------------------------------------- block, item, art
w(f'assets/{NS}/blockstates/{NAME}.json', {'variants': {f'facing={f}': {'model': f'{NS}:block/{NAME}', **rot} for f, rot in ROT.items()}})
# texture, block model and item model: the look agent's (tools/cluster_art.py), six crystals in the six primal colours
import cluster_art
cluster_art.write(A, NS, NAME, w, write_png)

# ---------------------------------------------------------------- loot: one essentia crystal of each primal (TC4 BlockCrystal drops one shard each)
w(f'data/{NS}/loot_table/blocks/{NAME}.json', {
    'type': 'minecraft:block', 'random_sequence': f'{NS}:blocks/{NAME}',
    'pools': [{'rolls': 1.0, 'bonus_rolls': 0.0, 'entries': [{
        'type': 'minecraft:item', 'name': f'{T}:essentia_crystal',
        'functions': [{'function': 'minecraft:set_components', 'components': {f'{T}:crystal_aspect': {'aspect': asp(p)}}}]}]} for p in PRIMALS]})

# ---------------------------------------------------------------- tags (the gadomancy lane reads these; both files, block and item)
w(f'data/c/tags/block/balanced_crystal_clusters.json', {'replace': False, 'values': [f'{NS}:{NAME}']})
w(f'data/c/tags/item/balanced_crystal_clusters.json', {'replace': False, 'values': [f'{NS}:{NAME}']})

# ---------------------------------------------------------------- aspects: the host's clusters (ask the item map) plus a balance
add_item_aspects(NAME, [('vitreus', 4), ('lux', 2), ('ordo', 2), ('praecantatio', 2)])

# ---------------------------------------------------------------- infusion (Q3a): the host's cluster recipe with the Balanced Shard at the centre
w(f'data/{NS}/recipe/infusion/{NAME}.json', {
    'type': f'{T}:infusion', 'catalyst': {'tag': 'c:balanced_shards'},
    'components': [{'tag': 'c:seeds/wheat'}, {'item': f'{T}:salis_mundus'}],
    'aspects': aspects([(p, 10) for p in PRIMALS] + [('vitreus', 10), ('vinculum', 5)]),
    'research': {'entry': f'{T}:crystal_farmer'},
    'result': {'count': 1, 'id': f'{NS}:{NAME}'}})
print('balanced crystal cluster data done')

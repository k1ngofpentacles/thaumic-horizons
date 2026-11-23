"""H1 cycle 1: research tab entries (alcheponics, alch_incubation, meat_growth, flesh_leather), crucible recipes, the two
simple items (nutrients, egg_incubated), their models, textures and aspects. Run from the module root (via gen_all.py)."""
import sys, os
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

# Original key -> our id (kept for later cycles). TC4 research -> Thaumaturge parents are listed per entry below.
KEYS = {
    'alcheponics': 'alcheponics', 'alchIncubation': 'alch_incubation', 'meatGrowth': 'meat_growth', 'fleshLeather': 'flesh_leather',
    'shardTrans': 'shard_trans',          # NOT built: no balanced crystal in Thaumaturge (design gap, see h1-1-notes.md)
    'etherealShard': 'ethereal_shard',    # H6
    'healingVat': 'healing_vat', 'incarnationVat': 'incarnation_vat', 'infusionVat': 'infusion_vat',
    'generalInfusion': 'general_infusion', 'instilledLoyalty': 'instilled_loyalty', 'runicCreature': 'runic_creature',
    'eldritchFangs': 'eldritch_fangs', 'portability': 'portability',
}
# TC4 aspect -> Thaumaturge (as forbidden-magic TtAspects.CONCEPTS): crop/plant herba, light lux, earth terra, water aqua,
# fire ignis, life/flesh victus, beast bestia, craft/cloth fabrico, order ordo, hunger desiderium, slime aqua.

# ---------------------------------------------------------------- research (original grid positions, col = x, row = y)
# Notes merge aspects that map to the same Thaumaturge aspect (amounts added). Original flags (secondary, special) have no
# Thaumaturge equivalent and are dropped.
entry('alcheponics', 0, 0, 'minecraft:wheat', ['thaumaturge:base_alchemy'], [('herba', 10), ('lux', 5)], ['thaumichorizons:crucible/alcheponics_' + c for c in
      ('wheat', 'carrot', 'potato', 'melon', 'pumpkin')], complexity=1)
entry('alch_incubation', 2, 0, f'{NS}:egg_incubated', [f'{NS}:alcheponics'], [('bestia', 4), ('victus', 2), ('ignis', 2)],
      [f'{NS}:crucible/egg_incubated'], complexity=1)
entry('meat_growth', 4, 0, 'minecraft:beef', [f'{NS}:alch_incubation'], [('victus', 10), ('bestia', 4), ('fabrico', 4)],
      [f'{NS}:crucible/meat_growth_{m}' for m in ('porkchop', 'beef', 'chicken')], complexity=2)
entry('flesh_leather', 6, -1, 'minecraft:leather', [f'{NS}:meat_growth'], [('victus', 4), ('fabrico', 10)],
      [f'{NS}:crucible/flesh_leather_{m}' for m in ('beef', 'porkchop', 'rotten_flesh')], complexity=1)
# STUB (pack test requires a research page listing the nutrients recipe): Incarnation at its original cell (10, 1). Parent is
# flesh_leather for now; a later cycle re-parents it on healing_vat (original) when that entry exists.
entry('incarnation_vat', 10, 1, 'minecraft:brewing_stand', [f'{NS}:flesh_leather'], [('victus', 8), ('fabrico', 8), ('bestia', 8), ('machina', 5)],
      [f'{NS}:crucible/nutrients'], meta=['hidden'], complexity=2)

# ---------------------------------------------------------------- crucible recipes (TC4 amounts kept)
def cr(key, research, pairs, catalyst, result, count=1, stage=1):
    w(f'data/{NS}/recipe/crucible/{key}.json', {
        'type': f'{T}:crucible', 'aspects': aspects(pairs), 'catalyst': it(catalyst),
        'research': gate(research, stage), 'result': {'count': count, 'id': result}})

crop = [('lux', 2), ('terra', 2), ('aqua', 2)]
block = [('lux', 3), ('terra', 3), ('aqua', 3)]
cr('alcheponics_wheat', 'alcheponics', crop, 'minecraft:wheat_seeds', 'minecraft:wheat', 2)
cr('alcheponics_carrot', 'alcheponics', crop, 'minecraft:carrot', 'minecraft:carrot', 2)
cr('alcheponics_potato', 'alcheponics', crop, 'minecraft:potato', 'minecraft:potato', 2)
cr('alcheponics_melon', 'alcheponics', block, 'minecraft:melon_seeds', 'minecraft:melon')
cr('alcheponics_pumpkin', 'alcheponics', block, 'minecraft:pumpkin_seeds', 'minecraft:pumpkin')
cr('egg_incubated', 'alch_incubation', [('ignis', 2), ('victus', 2)], 'minecraft:egg', f'{NS}:egg_incubated')
for m, item in (('porkchop', 'porkchop'), ('beef', 'beef'), ('chicken', 'chicken')):
    cr(f'meat_growth_{m}', 'meat_growth', [('victus', 3)], f'minecraft:{item}', f'minecraft:{item}', 2)
cr('flesh_leather_beef', 'flesh_leather', [('fabrico', 2)], 'minecraft:beef', 'minecraft:leather')
cr('flesh_leather_porkchop', 'flesh_leather', [('fabrico', 2)], 'minecraft:porkchop', 'minecraft:leather')
cr('flesh_leather_rotten_flesh', 'flesh_leather', [('fabrico', 2), ('ordo', 1)], 'minecraft:rotten_flesh', 'minecraft:leather')
# Nutrients: original gate incarnationVat (later cycle). The entry does not exist yet; the recipe is gated on it anyway.
cr('nutrients', 'incarnation_vat', [('desiderium', 2)], 'minecraft:sugar', f'{NS}:nutrients')

# ---------------------------------------------------------------- items: models, art, aspects
gen('nutrients'); gen('egg_incubated')
copy_from_jar({'textures/items/nutrients.png': 'item/nutrients.png', 'textures/items/eggincubated.png': 'item/egg_incubated.png'})
w(f'data/{T}/data_maps/item/base_aspects.json', {'values': {
    f'{NS}:nutrients': aspects([('desiderium', 2)]),
    f'{NS}:egg_incubated': aspects([('aqua', 2), ('victus', 2), ('bestia', 2)])}})
print('H1 cycle 1 data done')

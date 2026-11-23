"""H4-1 (self-infusion): the ten self_infusion recipes (original selfRecipes table, TC4 amounts raw, merged where two TC4 aspects map to
one), their research display infusions, the ten research entries at the original cells, the display icons. Run from the module root
via gen_all.py (after gen_h1_ritual.py).

Aspect map as the creature infusions (gen_h1_ritual.py): life/heal/flesh -> victus, craft -> fabrico, mind -> cognitio, armor ->
praemunio, crystal -> vitreus, man -> humanus, tool -> instrumentum, exchange -> permutatio, order -> ordo, plant -> herba, hunger ->
desiderium, light -> lux, water -> aqua, air -> aer, taint -> vitium, eldritch -> alienis, trap -> vinculum, beast -> bestia, motion ->
motus, mechanism -> machina, flight -> volatus, senses -> sensus, void -> vacuos, slime -> aqua (no Limus in Thaumaturge).

DESIGN GAP (flagged): Morphic Fingers wants a Balanced Shard; Thaumaturge has no balanced crystal. Stand-in: an Ordo essentia crystal."""
import sys, os
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

SWIFT2 = {'type': 'neoforge:components', 'items': 'minecraft:potion',
          'components': {'minecraft:potion_contents': {'potion': 'minecraft:strong_swiftness'}}}


def potion(p):
    return {'type': 'neoforge:components', 'items': 'minecraft:potion', 'components': {'minecraft:potion_contents': {'potion': p}}}


FISH = [it('minecraft:cod'), it('minecraft:salmon'), it('minecraft:tropical_fish'), it('minecraft:pufferfish')]
SHARD = {'tag': 'c:balanced_shards'}   # the Balanced Shard (H6-1)

# id: (name, research gate, display research, TC4 instability, aspects, components)
SELF = {
    1: ('quicksilver', 'self_infusion', 'human_infusion', 4, [('motus', 64), ('machina', 32), ('volatus', 32)],
        [SWIFT2, it('quicksilver'), it('ingot_void'), SWIFT2, it('quicksilver'), it('ingot_void')]),
    2: ('morphic', 'morphic_fingers', 'morphic_fingers', 6, [('instrumentum', 32), ('fabrico', 32), ('humanus', 32), ('permutatio', 16)],
        [it('arcane_workbench'), it('ingot_void'), SHARD, it('ingot_void')]),
    3: ('awakened_blood', 'self_infusion', 'human_infusion', 5, [('victus', 96), ('cognitio', 32)],
        [it('minecraft:golden_apple')] + [it('minecraft:glistering_melon_slice')] * 4 + [it('brain')]),
    4: ('diamondflesh', 'self_infusion', 'human_infusion', 6, [('praemunio', 32), ('vitreus', 32), ('humanus', 16)],
        [it('minecraft:diamond_helmet'), it('minecraft:diamond'), it('minecraft:diamond_chestplate'), it('minecraft:diamond_block'),
         it('minecraft:diamond_leggings'), it('minecraft:diamond'), it('minecraft:diamond_boots'), it('minecraft:diamond_block')]),
    5: ('silverwood_heart', 'silver_heart', 'silver_heart', 7, [('ordo', 32), ('victus', 32), ('permutatio', 16)],
        [it('sapling_silverwood'), it('log_silverwood'), it('shimmerleaf'), it('log_silverwood')]),
    6: ('synthskin', 'synth_skin', 'synth_skin', 6, [('herba', 32), ('desiderium', 32), ('lux', 32), ('humanus', 16)],
        [{'tag': 'minecraft:leaves'}, {'tag': 'minecraft:saplings'}, it('minecraft:poppy'), it('minecraft:vine')]),
    7: ('amphibious', 'amphibious', 'amphibious', 7, [('aqua', 64), ('aer', 64), ('victus', 32), ('permutatio', 16)],
        [FISH, potion('minecraft:long_water_breathing'), FISH, potion('minecraft:water_breathing')]),
    8: ('warped_tumor', 'warped_tumor', 'warped_tumor', 12,
        [('vitium', 64), ('alienis', 48), ('vinculum', 32), ('victus', 24), ('permutatio', 16)],
        [it('flesh_block'), it('bath_salts'), it('minecraft:nether_star'), it('obsidian_totem'), it('minecraft:nether_star'), it('sanity_soap')]),
    9: ('spider_climb', 'spider_climb', 'spider_climb', 8, [('bestia', 32), ('motus', 48), ('aqua', 32)],
        [it('minecraft:cobweb'), it('fabric'), it('minecraft:cobweb'), it('minecraft:ladder'), it('minecraft:cobweb'), it('fabric'),
         it('minecraft:cobweb'), it('minecraft:ladder')]),
    10: ('chameleon_skin', 'chameleon_skin', 'chameleon_skin', 7, [('sensus', 48), ('permutatio', 32), ('vacuos', 32)],
         [it('minecraft:spider_eye'), it('minecraft:red_dye'), it('minecraft:lapis_lazuli'), it('minecraft:yellow_dye'),
          it('minecraft:ink_sac'), it('minecraft:bone_meal')]),
}
# an ingredient list in a recipe component slot: a list of item ingredients is allowed by the codec
for sid, (name, research, display_research, inst, asp_pairs, comps) in SELF.items():
    w(f'data/{NS}/recipe/self_infusion/{name}.json', {
        'type': f'{NS}:self_infusion', 'infusion': sid, 'components': comps, 'aspects': aspects(asp_pairs),
        'instability': inst, 'requires': gate(research, 1)})
    # the page the research book draws: an infusion over the unobtainable dummy catalyst, resulting in the display icon
    w(f'data/{NS}/recipe/infusion/display_self_{name}.json', {
        'type': f'{T}:infusion', 'catalyst': it(f'{NS}:vat_dummy'), 'components': comps, 'aspects': aspects(asp_pairs),
        'instability': instab(inst), 'research': gate(display_research, 1), 'result': {'count': 1, 'id': f'{NS}:self_{name}'}})

# ---------------------------------------------------------------- research (original cells)
def disp(*names):
    return [f'{NS}:infusion/display_self_{n}' for n in names]

H = f'{NS}:'
entry('self_infusion', 14, 1, f'{NS}:textures/item/human_infusion.png', [f'{H}general_infusion', f'{H}clone_self'],
      [('humanus', 6), ('praecantatio', 6), ('fabrico', 6)], [], meta=['hidden'], complexity=3)
entry('human_infusion', 16, 1, f'{NS}:self_quicksilver', [f'{H}self_infusion'], [('humanus', 1)],
      disp('quicksilver', 'awakened_blood', 'diamondflesh'), meta=['hidden'], complexity=1)
entry('morphic_fingers', 19, 2, f'{NS}:self_morphic', [f'{H}human_infusion'],
      [('humanus', 3), ('fabrico', 3), ('instrumentum', 3), ('permutatio', 2)], disp('morphic'), meta=['hidden'], complexity=2)
entry('silver_heart', 19, -1, f'{NS}:self_silverwood_heart', [f'{H}human_infusion'],
      [('humanus', 3), ('ordo', 3), ('victus', 3)], disp('silverwood_heart'), meta=['hidden'], complexity=2)
entry('synth_skin', 19, 0, f'{NS}:self_synthskin', [f'{H}human_infusion'],
      [('humanus', 3), ('herba', 3), ('desiderium', 3)], disp('synthskin'), meta=['hidden'], complexity=2)
entry('amphibious', 19, 1, f'{NS}:self_amphibious', [f'{H}human_infusion'],
      [('humanus', 3), ('aer', 3), ('aqua', 3)], disp('amphibious'), meta=['hidden'], complexity=2)
entry('warped_tumor', 19, 4, f'{NS}:self_warped_tumor', [f'{H}human_infusion'],
      [('humanus', 15), ('vitium', 12), ('alienis', 9), ('victus', 6), ('permutatio', 3)], disp('warped_tumor'), meta=['hidden'], complexity=3)
entry('spider_climb', 19, 3, f'{NS}:self_spider_climb', [f'{H}human_infusion'],
      [('humanus', 3), ('bestia', 3), ('motus', 3), ('aqua', 3)], disp('spider_climb'), meta=['hidden'], complexity=2)
entry('chameleon_skin', 19, -2, f'{NS}:self_chameleon_skin', [f'{H}human_infusion'],
      [('sensus', 4), ('permutatio', 4), ('vacuos', 4)], disp('chameleon_skin'), meta=['hidden'], complexity=2)

# ---------------------------------------------------------------- art: the original icons (LGPL); amphibious uses the vanilla raw fish
copy_from_jar({
    'textures/items/humaninfusion.png': 'item/human_infusion.png',
    'textures/items/quicksilverlimbs.png': 'item/self_quicksilver.png',
    'textures/items/morphicfingers.png': 'item/self_morphic.png',
    'textures/items/awakenedblood.png': 'item/self_awakened_blood.png',
    'textures/items/diamondskin.png': 'item/self_diamondflesh.png',
    'textures/items/silverwoodheart.png': 'item/self_silverwood_heart.png',
    'textures/items/synthskin.png': 'item/self_synthskin.png',
    'textures/items/warpedtumor.png': 'item/self_warped_tumor.png',
    'textures/items/spiderclimb.png': 'item/self_spider_climb.png',
    'textures/items/chameleonskin.png': 'item/self_chameleon_skin.png',
})
for sid, (name, *_rest) in SELF.items():
    if name == 'amphibious':
        w(f'assets/{NS}/models/item/self_amphibious.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'minecraft:item/cod'}})
    else:
        gen(f'self_{name}')
print('H4-1 self-infusion data done')

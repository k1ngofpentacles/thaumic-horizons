"""H1-4 (creature infusion): research entries infusion_vat, general_infusion, instilled_loyalty, runic_creature, eldritch_fangs,
portability (original grid cells), the Modified Runic Matrix infusion, the ten creature_infusion recipes with their research display
infusions, block/item models and our own matrix textures. Run from the module root via gen_all.py (after gen_h1_vat.py).

TC4 aspects map as in the rest of the port: life, heal -> victus; flesh -> forbiddenmagic:corpus (CORPUS); craft -> fabrico; magic -> praecantatio; beast ->
bestia; motion/travel -> motus; mechanism -> machina; flight -> volatus; weapon -> aversio; metal -> metallum; armor -> praemunio;
crystal -> vitreus; mind -> cognitio; exchange -> permutatio; eldritch -> alienis; energy -> potentia;
weather -> thaumadditions:ventus (aer x1.5 rounded up without Thaumic Additions, user 2026-11-27); void -> vacuos;
trap -> vinculum; poison -> mortuus + alkimia (the amount split in two). Amounts are the original critterRecipes numbers; instability
is the original's number (used raw by the vat: symmetry + instability, capped 25)."""
import sys, os
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

# ---------------------------------------------------------------- the ten recipes (facts 4.1)
SWIFT2 = {'type': 'neoforge:components', 'items': 'minecraft:potion',
          'components': {'minecraft:potion_contents': {'potion': 'minecraft:strong_swiftness'}}}
NITOR = {'tag': 'thaumaturge:nitors'}
JAR = {'tag': f'{NS}:portability_jar'}
SYRINGE = it(f'{NS}:blood_syringe')
# name: (research gate, TC4 instability as the original, aspects, components)
INFUSIONS = {
    'quicksilver_limbs': ('infusion_vat', 3, [('motus', 16), ('machina', 8), ('volatus', 4)], [SWIFT2, it('quicksilver'), it('quicksilver')]),
    'thaumium_claws': ('infusion_vat', 3, [('aversio', 12), ('metallum', 8), ('praecantatio', 8)], [it('thaumium_sword'), it('thaumium_sword')]),
    'awakened_blood': ('infusion_vat', 4, [('victus', 24), ('cognitio', 4)],
                       [it('minecraft:glistering_melon_slice'), SYRINGE, it('minecraft:golden_apple'), SYRINGE]),
    'diamondflesh': ('infusion_vat', 4, [('praemunio', 16), ('vitreus', 16), ('bestia', 8)],
                     [it('minecraft:leather'), it('minecraft:diamond'), it('minecraft:diamond')]),
    'enderheart': ('infusion_vat', 6, [('alienis', 16), ('motus', 16), (CORPUS, 16)],
                   [it('minecraft:ender_pearl'), it('minecraft:egg'), it('minecraft:egg')]),
    'shockskin': ('infusion_vat', 5, [('potentia', 16), ('aversio', 12), (VENTUS, 4)],
                  [it('minecraft:quartz'), crystal('aer'), it('minecraft:quartz'), it('minecraft:redstone')]),
    'instilled_loyalty': ('infusion_vat', 6, [('cognitio', 4), ('bestia', 3), ('permutatio', 3)],
                          [it('minecraft:saddle'), it('brain'), it('minecraft:golden_apple')]),
    'runic_hide': ('runic_creature', 7, [('praemunio', 16), ('praecantatio', 32), ('potentia', 16), (CORPUS, 8)],
                   [it('minecraft:diamond'), it('amber'), it('fabric'), NITOR, it('scribing_tools')]),
    'eldritch_fangs': ('eldritch_fangs', 8, [('alienis', 8), ('aversio', 16), ('metallum', 16), ('mortuus', 16), ('alkimia', 16)],
                       [it('ingot_void'), it('vishroom'), it('ingot_void'), it('vishroom')]),
    'portability': ('infusion_vat', 6, [('vacuos', 16), ('vinculum', 16)], [JAR, it('minecraft:ender_pearl')]),
}
def write_infusion(name, suffix, research, inst, asp_pairs, comps, cond):
    c = {'neoforge:conditions': cond} if cond else {}
    w(f'data/{NS}/recipe/creature_infusion/{name}{suffix}.json', c | {
        'type': f'{NS}:creature_infusion', 'trait': f'{NS}:{name}', 'components': comps, 'aspects': aspects(asp_pairs),
        'instability': inst, 'requires': gate(research, 1)})
    # the page the research book draws: an infusion over the unobtainable dummy catalyst (the real altar can never craft it)
    w(f'data/{NS}/recipe/infusion/display_{name}{suffix}.json', c | {
        'type': f'{T}:infusion', 'catalyst': it(f'{NS}:vat_dummy'), 'components': comps, 'aspects': aspects(asp_pairs),
        'instability': instab(inst), 'research': gate(research, 1), 'result': {'count': 1, 'id': f'{NS}:infusion_{name}'}})


# ventus (TC4 WEATHER, user 2026-11-27) needs Thaumic Additions: <name>.json loads with it, <name>_no_thaumadditions.json (aer x1.5,
# rounded up) without it. The research page lists both display ids; the one that did not load is skipped.
NO_ADDITIONS = f'_no_{ADDITIONS}'
for name, (research, inst, asp_pairs, comps) in INFUSIONS.items():
    if any(a == VENTUS for a, _ in asp_pairs):
        write_infusion(name, '', research, inst, asp_pairs, comps, [loaded(ADDITIONS)])
        write_infusion(name, NO_ADDITIONS, research, inst, addon_fallback(asp_pairs, VENTUS, 'aer'), comps, [not_loaded(ADDITIONS)])
    else:
        write_infusion(name, '', research, inst, asp_pairs, comps, None)

# the jar Portability wants: lane A's critter jar (an empty tag until it exists)
w(f'data/{NS}/tags/item/portability_jar.json', {'replace': False, 'values': [{'id': f'{NS}:soul_jar', 'required': False}]})

# ---------------------------------------------------------------- the matrix: Runic Matrix + 2 Salis Mundus + 2 blood syringes
infusion('modified_matrix', 'infusion_vat', [('victus', 32), ('fabrico', 32), ('praecantatio', 32), ('bestia', 32)],
         it('infusion_matrix'), [it('salis_mundus'), SYRINGE, it('salis_mundus'), SYRINGE], 10, 'vat_matrix')

# ---------------------------------------------------------------- research (original cells)
entry('infusion_vat', 10, -1, f'{NS}:vat_matrix', [f'{NS}:healing_vat', f'{NS}:focus_containment', f'~{T}:infusion'],
      [('praecantatio', 5), ('victus', 5), ('fabrico', 5), ('bestia', 5)], [f'{NS}:infusion/modified_matrix'],
      meta=['hidden'], complexity=3,
      addenda=[{'text': f'research.{NS}.infusion_vat.addendum_0', 'required_research': [f'{NS}:incarnation_vat']}])
DISPLAYS = lambda names: [f'{NS}:infusion/display_{n}' for n in names]
entry('general_infusion', 12, -3, f'{NS}:infusion_enderheart', [f'{NS}:infusion_vat'], [('bestia', 1)],
      DISPLAYS(['quicksilver_limbs', 'thaumium_claws', 'awakened_blood', 'diamondflesh', 'enderheart', 'shockskin', 'shockskin' + NO_ADDITIONS]),
      meta=['hidden', 'round'], complexity=1)
entry('instilled_loyalty', 15, -1, f'{NS}:infusion_instilled_loyalty', [f'{NS}:general_infusion'],
      [('cognitio', 4), ('bestia', 3), ('permutatio', 3)], DISPLAYS(['instilled_loyalty']), meta=['hidden'], complexity=2)
entry('runic_creature', 15, -3, f'{T}:textures/research/r_runicupg.png', [f'{NS}:general_infusion', f'~{T}:runic_shielding'],
      [('potentia', 4), ('praemunio', 4), ('praecantatio', 4)], DISPLAYS(['runic_hide']), meta=['hidden'], complexity=2)
entry('eldritch_fangs', 15, -2, f'{NS}:infusion_eldritch_fangs', [f'{NS}:general_infusion', f'~{T}:cap_void'],
      [('alienis', 4), ('aversio', 4), ('mortuus', 4)], DISPLAYS(['eldritch_fangs']), meta=['hidden'], complexity=2)
entry('portability', 15, -4, f'{NS}:infusion_portability', [f'{NS}:general_infusion'],
      [('vacuos', 4), ('vinculum', 4)], DISPLAYS(['portability']), meta=['hidden'], complexity=2)

# ---------------------------------------------------------------- art: the infusion icons and the dummy come from the original (LGPL); the matrix art is ours
copy_from_jar({
    'textures/items/quicksilverlimbs.png': 'item/infusion_quicksilver_limbs.png',
    'textures/items/thaumclaws.png': 'item/infusion_thaumium_claws.png',
    'textures/items/awakenedblood.png': 'item/infusion_awakened_blood.png',
    'textures/items/enderheart.png': 'item/infusion_enderheart.png',
    'textures/items/shockskin.png': 'item/infusion_shockskin.png',
    'textures/items/instilledloyalty.png': 'item/infusion_instilled_loyalty.png',
    'textures/items/runichide.png': 'item/infusion_runic_hide.png',
    'textures/items/eldritchfangs.png': 'item/infusion_eldritch_fangs.png',
    'textures/items/portability.png': 'item/infusion_portability.png',
    'textures/items/vat.png': 'item/vat_dummy.png',
})
for n in ['quicksilver_limbs', 'thaumium_claws', 'awakened_blood', 'diamondflesh', 'enderheart', 'shockskin', 'instilled_loyalty',
          'runic_hide', 'eldritch_fangs', 'portability']:
    gen(f'infusion_{n}')
gen('vat_dummy')

# Modified Runic Matrix: the cubes are the host's arcane stone by reference (the original used Thaumcraft's arcane_stone); the purple glow pass is our own.

def glow_px():
    px = []
    for y in range(16):
        for x in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5 / 10.6
            a = max(60, int(230 * (1.0 - d * 0.7)))
            px.append((204, 26, 255, a))
    return px

write_png(os.path.join(A, 'textures/block/matrix_glow.png'), 16, 16, glow_px())
w(f'assets/{NS}/models/block/vat_matrix.json', {
    'textures': {'0': f'{T}:block/arcane_stone_1', 'particle': f'{T}:block/arcane_stone_1'},
    'elements': [box([4, 2, 4], [12, 10, 12], '#0')]})
block_state_simple('vat_matrix')
w(f'assets/{NS}/models/item/vat_matrix.json', {'parent': f'{NS}:block/vat_matrix'})
print('H1-4 ritual data done')

"""H2 cycle 1 (lane A): the soul machines (Soul Sieve, Inspiratron, Soulforge, Soul Beacon), Knowledge Fragment, Corpse Effigy, Mirrored
Amulet, Lost Soul spawn egg. Writes research entries (original grid cells), infusion recipes (TC4 amounts kept, instability /2.5), block
and item models, blockstates, loot tables, the Curios necklace tag, and art: original textures copied from the Horizons jar (LGPL),
everything Thaumcraft-derived drawn new (brain, brine, fragment icon). Run from the module root via gen_all.py (after gen_h1_jar.py).
Lang: lang_h2_souls.py.

TC4 -> Thaumaturge aspects used: SOUL spiritus, TRAP vinculum, EARTH terra, EXCHANGE permutatio, HEAL victus, MIND cognitio,
MECHANISM machina, ORDER ordo, CRAFT fabrico, MAN humanus, TRAVEL motus, DEATH mortuus, ENTROPY perditio, VOID vacuos."""
import math, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

# ---------------------------------------------------------------- research (original cells; col = x, row = y)
PRIMARY = ['thaumaturge:jar_brain', 'thaumaturge:infusion', '~thaumaturge:scanned/item/minecraft/soul_sand']
entry('soul_extractor', 5, 6, f'{NS}:soul_sieve', PRIMARY,
      [('spiritus', 4), ('vinculum', 4), ('terra', 4), ('permutatio', 4)], [f'{NS}:infusion/soul_sieve'], warp=3, meta=['hidden'], complexity=1)
entry('soul_knowledge', 7, 6, f'{NS}:inspiratron', [f'{NS}:soul_extractor'],
      [('spiritus', 4), ('victus', 4), ('cognitio', 4)], [f'{NS}:infusion/inspiratron'], warp=2, meta=['hidden'], complexity=2)
entry('soul_assembler', 9, 6, f'{NS}:soulforge', [f'{NS}:soul_knowledge'],
      [('spiritus', 4), ('victus', 4), ('cognitio', 4)], [f'{NS}:infusion/soulforge'], warp=2, meta=['hidden'], complexity=3)
entry('clone_villager', 11, 4, f'{NS}:corpse_effigy', [f'{NS}:incarnation_vat', f'{NS}:soul_assembler'],
      [('spiritus', 8), ('humanus', 8), ('victus', 8)], [f'{NS}:infusion/corpse_effigy'], warp=3, meta=['hidden'], complexity=3)
entry('nightmare', 13, 4, 'minecraft:skeleton_skull', [f'{NS}:clone_villager'],
      [('spiritus', 1)], [], meta=['hidden', 'round'], complexity=1)
entry('clone_self', 15, 4, f'{NS}:soul_beacon', [f'{NS}:nightmare', 'thaumaturge:primordial_pearl'],
      [('spiritus', 4), ('vinculum', 4), ('humanus', 4), ('victus', 4)], [f'{NS}:infusion/soul_beacon'], warp=5, meta=['hidden'], complexity=2)
entry('mirror_amulet', 17, 4, f'{NS}:mirrored_amulet', [f'{NS}:clone_self', '~thaumaturge:mirror'],
      [('mortuus', 5), ('perditio', 5), ('vacuos', 5)], [f'{NS}:infusion/mirrored_amulet'], meta=['hidden'], complexity=2)

# ---------------------------------------------------------------- infusion recipes (original ingredients, mapped)
pearl = it('primordial_pearl')
infusion('soul_sieve', 'soul_extractor', [('spiritus', 16), ('machina', 8), ('permutatio', 8)], it('minecraft:hopper'),
         [it('amber'), it('fabric'), it('minecraft:piston'), it('amber'), it('fabric'), it('minecraft:piston')], 4, 'soul_sieve')
infusion('inspiratron', 'soul_knowledge', [('victus', 8), ('cognitio', 16), ('ordo', 8), ('spiritus', 8)], it('jar_brain'),
         [it('scribing_tools'), it('ingot_thaumium'), it('minecraft:golden_apple'), it('ingot_thaumium')], 5, 'inspiratron')
infusion('soulforge', 'soul_assembler', [('spiritus', 16), ('fabrico', 16), ('permutatio', 16), ('cognitio', 32), ('victus', 16)], it('jar_normal'),
         [it('jar_brain'), it('minecraft:golden_apple'), it('filter'), it('jar_brain'), it('minecraft:golden_apple'), it('filter')], 6, 'soulforge')
infusion('corpse_effigy', 'clone_villager', [('fabrico', 8), ('humanus', 8)], it('brain'),
         [it('minecraft:rotten_flesh'), it('minecraft:bone')] * 4, 3, 'corpse_effigy')
infusion('soul_beacon', 'clone_self', [('spiritus', 16), ('vinculum', 32), ('motus', 32), ('mortuus', 32)], pearl,
         [it('jar_normal'), it('ingot_void'), it('minecraft:ender_eye'), it('minecraft:beacon'), it('minecraft:ender_eye'), it('ingot_void')], 8, 'soul_beacon')
# the original's middle ingredient (Items.field_151148_bJ) is the empty map, as in the Hand Mirror recipe
infusion('mirrored_amulet', 'mirror_amulet', [('mortuus', 16), ('perditio', 32), ('vacuos', 32)], pearl,
         [it('amulet_mundane'), it('minecraft:map'), it('mirror')], 6, 'mirrored_amulet')

# ---------------------------------------------------------------- blocks: particle-only models (drawn by block entity renderers), states, loot
for name, particle in (('soul_sieve', 'minecraft:block/soul_sand'), ('inspiratron', 'minecraft:block/glass'),
                       ('soulforge', 'minecraft:block/glass'), ('soul_beacon', 'minecraft:block/iron_block')):
    w(f'assets/{NS}/models/block/{name}.json', {'textures': {'particle': particle}})
    block_state_simple(name)
    drop_self_loot(name)

BLOCK_DISPLAY = {
    'gui': disp([0, 0, 0], [30, 225, 0], 0.625),
    'ground': disp([0, 3, 0], [0, 0, 0], 0.25),
    'fixed': disp([0, 0, 0], [0, 0, 0], 0.5),
    'thirdperson_righthand': disp([0, 2.5, 0], [75, 45, 0], 0.375),
    'firstperson_righthand': disp([0, 0, 0], [0, 45, 0], 0.4),
}
for name in ('soul_sieve', 'inspiratron', 'soulforge', 'soul_beacon'):
    w(f'assets/{NS}/models/item/{name}.json', {'parent': 'minecraft:builtin/entity', 'display': BLOCK_DISPLAY})
# the effigy stands upright (the item renderer draws the biped at half size)
w(f'assets/{NS}/models/item/corpse_effigy.json', {'parent': 'minecraft:builtin/entity', 'display': {
    'gui': disp([0, -0.5, 0], [20, 200, 0], 0.9), 'ground': disp([0, 3, 0], [0, 0, 0], 0.4), 'fixed': disp([0, 0, 0], [0, 180, 0], 0.7),
    'thirdperson_righthand': disp([0, 2.5, 1], [0, 0, 0], 0.5), 'firstperson_righthand': disp([0, 0, 0], [0, 180, 0], 0.5)}})
gen('mirrored_amulet'); gen('knowledge_fragment')
spawn_egg_model('lost_soul')

# amulets of this kind are Curios necklaces
w('data/curios/tags/item/necklace.json', {'replace': False, 'values': [f'{NS}:mirrored_amulet']})

# loose aspects (original registerObjectTag: amulet DEATH8 VOID6 GREED6 TRAVEL6)
add_item_aspects('mirrored_amulet', [('mortuus', 8), ('vacuos', 6), ('desiderium', 6), ('motus', 6)])

# ---------------------------------------------------------------- art copied from the original jar (LGPL, clean by the art audit)
copy_from_jar({
    'textures/models/soulsieve.png': 'model/soulsieve.png', 'textures/models/inspiratron.png': 'model/inspiratron.png',
    'textures/models/soulforge.png': 'model/soulforge.png', 'textures/models/soulbeacon.png': 'model/soulbeacon.png',
    'textures/models/corpseeffigy.png': 'model/corpseeffigy.png', 'textures/models/corpseeffigyrevived.png': 'model/corpseeffigyrevived.png',
    'textures/misc/soul.png': 'entity/soul.png',
    'textures/gui/guisieve.png': 'gui/soul_sieve.png', 'textures/gui/guiinspiratron.png': 'gui/inspiratron.png',
    'textures/items/amuletmirror.png': 'item/mirrored_amulet.png'})

# ---------------------------------------------------------------- art drawn here (the originals were Thaumcraft-derived or its model's)
def noise(x, y, s):
    return ((x * 73856093) ^ (y * 19349663) ^ (s * 83492791)) % 97 / 97.0

def brain_tex():
    """32 x 24: pink brain with darker creases (the box unwraps of three boxes; every texel the same family of colours)."""
    px = []
    for y in range(24):
        for x in range(32):
            n = noise(x, y, 11)
            crease = 0.78 if (x * 3 + y * 5) % 7 in (0, 1) else 1.0
            k = (0.86 + 0.28 * n) * crease
            px.append((min(255, int(222 * k)), min(255, int(150 * k)), min(255, int(160 * k)), 255))
    return px

def brine_tex():
    """64 x 32: translucent green-grey brine with a few lighter flecks."""
    px = []
    for y in range(32):
        for x in range(64):
            n = noise(x, y, 23)
            a = 150 + int(30 * n)
            px.append((int(80 + 40 * n), int(150 + 40 * n), int(120 + 30 * n), a))
    return px

write_png(os.path.join(A, 'textures/model/brain.png'), 32, 24, brain_tex())
write_png(os.path.join(A, 'textures/model/brine.png'), 64, 32, brine_tex())

def fragment_icon():
    """16 x 16: a torn scrap of parchment with a violet glow in it."""
    SS = 4
    def inside(x, y):
        # a slightly skewed rectangle with a notch
        if not (3.0 + (y - 8) * 0.06 <= x <= 12.5 + (y - 8) * 0.06 and 2.0 <= y <= 14.0):
            return False
        return not (x > 10.5 and y < 4.5)
    px = []
    for y in range(16):
        for x in range(16):
            hits = sum(1 for j in range(SS) for i in range(SS) if inside(x + (i + 0.5) / SS, y + (j + 0.5) / SS))
            a = hits * 255 // (SS * SS)
            if not a:
                px.append((0, 0, 0, 0)); continue
            n = noise(x, y, 5)
            glow = max(0.0, 1.0 - math.hypot(x - 7.5, y - 8.0) / 5.0)
            r = int(222 - 70 * glow + 14 * n); g = int(205 - 110 * glow + 14 * n); b = int(160 + 70 * glow + 14 * n)
            if x in (3, 4) or y in (2, 13):
                r, g, b = int(r * 0.8), int(g * 0.8), int(b * 0.8)
            px.append((min(255, r), min(255, g), min(255, b), a))
    return px
write_png(os.path.join(A, 'textures/item/knowledge_fragment.png'), 16, 16, fragment_icon())
# the datapack half of the Concilium API: entity types listed here are refused by the vat's creature infusion (ThaumicHorizonsApi)
w(f'data/{NS}/tags/entity_type/creature_infusion_banned.json', {'replace': False, 'values': []})
print('H2 souls data done')

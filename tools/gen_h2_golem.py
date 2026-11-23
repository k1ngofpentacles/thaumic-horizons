"""H2 cycle 2 (lane C): the Animation Powder golem and the Animation focus. Writes the 16 material block tags, the powder and the
Animated Golem item models and art (original art from the 1.7.10 jar, LGPL), the golem's eye and crack textures, the Animation spell part
and its icon, the research entries golem_powder and focus_animation, the powder's crucible recipe and the focus infusion.
Run from the module root (via gen_all.py). Lang: lang_h2_golem.py. Set TH_ORIGINAL_JAR when the module is not in mods/thaumic-horizons."""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

# ---------------------------------------------------------------- material tags (first match wins in GolemMaterials.ORDER)
def opt(i):
    return {'id': i, 'required': False}

def mat(name, values):
    w(f'data/{NS}/tags/block/golem_material/{name}.json', {'replace': False, 'values': values})

mat('grass', ['minecraft:grass_block', 'minecraft:mycelium'])
mat('dirt', ['minecraft:dirt', 'minecraft:coarse_dirt', 'minecraft:rooted_dirt', 'minecraft:podzol', 'minecraft:mud', 'minecraft:gravel',
             'minecraft:farmland'])
mat('wood', ['#minecraft:logs', '#minecraft:planks', 'minecraft:pumpkin', 'minecraft:carved_pumpkin', 'minecraft:jack_o_lantern',
             'minecraft:melon', 'minecraft:bookshelf', 'minecraft:note_block', 'minecraft:crafting_table'])
mat('plant', ['#minecraft:leaves', 'minecraft:hay_block', 'minecraft:moss_block', 'minecraft:dried_kelp_block', 'minecraft:sculk'])
mat('rock', ['#minecraft:base_stone_overworld', '#minecraft:base_stone_nether', '#minecraft:stone_bricks'])
metal = ['minecraft:iron_block', 'minecraft:gold_block', 'minecraft:diamond_block', 'minecraft:emerald_block', 'minecraft:netherite_block',
         'minecraft:anvil', 'minecraft:chipped_anvil', 'minecraft:damaged_anvil']
for wax in ('', 'waxed_'):
    metal.append(f'minecraft:{wax}copper_block')
    for pre in ('exposed_', 'weathered_', 'oxidized_'):
        metal.append(f'minecraft:{wax}{pre}copper')
    for pre in ('', 'exposed_', 'weathered_', 'oxidized_'):
        metal.append(f'minecraft:{wax}{pre}cut_copper')
mat('metal', metal + [opt('#c:storage_blocks/iron'), opt('#c:storage_blocks/gold'), opt('#c:storage_blocks/copper'),
                      opt('#c:storage_blocks/netherite'), opt('#c:storage_blocks/steel')])
mat('cloth', ['#minecraft:wool', '#minecraft:wool_carpets', 'minecraft:sponge', 'minecraft:wet_sponge'])
mat('sand', ['#minecraft:sand', 'minecraft:soul_sand', 'minecraft:soul_soil'])
mat('redstone', ['minecraft:redstone_block', 'minecraft:redstone_lamp', 'minecraft:observer', 'minecraft:target', 'minecraft:piston',
                 'minecraft:sticky_piston'])
mat('tnt', ['minecraft:tnt'])
mat('ice', ['#minecraft:ice', 'minecraft:snow', 'minecraft:snow_block'])
mat('cactus', ['minecraft:cactus'])
mat('clay', ['minecraft:clay', '#minecraft:terracotta', 'minecraft:mud_bricks', 'minecraft:packed_mud'])
mat('cake', ['minecraft:cake'])
mat('web', ['minecraft:cobweb'])
mat('void', [])   # reserved for voidlings (a later phase)

# ---------------------------------------------------------------- items: models and original art
gen('golem_powder')
gen('animated_golem')
copy_from_jar({'textures/items/golempowder.png': 'item/golem_powder.png',
               'textures/items/golempowder.png.mcmeta': 'item/golem_powder.png.mcmeta',
               'textures/items/golem.png': 'item/animated_golem.png',
               'textures/models/golemeyeoverlay.png': 'entity/golem_eyes.png'})

# crack overlay (original: a damage texture drawn at alpha 1 - health share): a few dark forking lines on 16 x 16
def cracks():
    cells = set()
    def line(x0, y0, x1, y1):
        n = max(abs(x1 - x0), abs(y1 - y0))
        for i in range(n + 1):
            cells.add((round(x0 + (x1 - x0) * i / n), round(y0 + (y1 - y0) * i / n)))
    line(3, 0, 5, 6); line(5, 6, 4, 10); line(4, 10, 7, 15); line(5, 6, 9, 8); line(9, 8, 12, 7); line(9, 8, 10, 13)
    line(13, 0, 11, 4); line(11, 4, 14, 9)
    px = []
    for y in range(16):
        for x in range(16):
            px.append((22, 18, 14, 235) if (x, y) in cells else (0, 0, 0, 0))
    return px
write_png(os.path.join(A, 'textures/entity/golem_damage.png'), 16, 16, cracks())

# ---------------------------------------------------------------- the Animation spell part
def setting(key, lo, hi, default, complexity, labels=None):
    s = {'key': key, 'min': lo, 'max': hi, 'name': f'spell.{NS}.setting.{key}', 'default': default, 'complexity': complexity}
    if labels:
        s['labels'] = [f'spell.{NS}.value.animation.{key}.{v}' for v in labels]
    return s

# The original charged by block (500 to 1250 centivis of each primal), paid from the caster's hotbar wands; the part itself adds a small base.
w(f'data/{NS}/thaumaturge/spell_part/animation.json', {
    'aspect': f'{T}:motus', 'behavior': {'type': f'{NS}:animation'}, 'color': 0xE55400, 'complexity': 8, 'vis': 0.5,
    'icon': f'{NS}:textures/foci/animation.png',
    'research': {'entry': f'{NS}:focus_animation'},
    'settings': [setting('extend', 0, 3, 0, 2.0),
                 setting('berserk', 0, 1, 0, 3.0, labels=['off', 'on']),
                 setting('detonation', 0, 1, 0, 3.0, labels=['off', 'on'])]})

def icon():
    """32 x 32 white: a golem (head, torso, arms, legs)."""
    SS = 4
    def inside(x, y):
        head = 11.5 <= x <= 20.5 and 3 <= y <= 11
        torso = 10 <= x <= 22 and 12 <= y <= 22
        arms = (5.5 <= x <= 9 or 23 <= x <= 26.5) and 12 <= y <= 24
        legs = (10.5 <= x <= 15 or 17 <= x <= 21.5) and 23 <= y <= 30
        eyes = (13 <= x <= 14.5 or 17.5 <= x <= 19) and 6 <= y <= 7.5
        return (head or torso or arms or legs) and not eyes
    px = []
    for y in range(32):
        for x in range(32):
            hits = sum(1 for j in range(SS) for i in range(SS) if inside(x + (i + 0.5) / SS, y + (j + 0.5) / SS))
            a = hits * 255 // (SS * SS)
            px.append((255, 255, 255, a) if a else (0, 0, 0, 0))
    return px
write_png(os.path.join(A, 'textures/foci/animation.png'), 32, 32, icon())

# ---------------------------------------------------------------- research and recipes
# Original golemPowder (12, 1), concealed; parents GOLEMTHAUMIUM, ADVANCEDGOLEM (host: golemancy basics and the golem mastery) and the vat.
entry('golem_powder', 12, 1, f'{NS}:golem_powder', [f'{T}:base_golemancy', f'{T}:golem_direct', f'{NS}:incarnation_vat'],
      [('humanus', 3), ('spiritus', 3), ('motus', 3), ('fabrico', 3)], [f'{NS}:crucible/golem_powder'], meta=['hidden'], complexity=3)
crucible('golem_powder', 'golem_powder', [('humanus', 4), ('spiritus', 4), ('motus', 4)], it('salis_mundus'), 'golem_powder')

# Original focusAnimation (12, -1), concealed; parents PRIMPEARL and golemPowder.
entry('focus_animation', 12, -1, f'focus:{NS}:animation', [f'{T}:primordial_pearl', f'{NS}:golem_powder'],
      [('humanus', 5), ('motus', 5), ('spiritus', 5), ('fabrico', 3)], [f'{NS}:infusion/focus_animation'], meta=['hidden'], complexity=3)
preset = {'style': 'instant', 'root': {'part': f'{T}:origin', 'children': [{'part': f'{T}:touch', 'children': [{'part': f'{NS}:animation'}]}]}}
# Original: a primordial pearl with two blank golem cores, two of the player's blood syringes and the six golem upgrades (air, earth, fire,
# water, order, entropy); humanus 64, motus 64, spiritus 64, fabrico 64; instability 10. Port: the cores are simple mechanisms, the
# upgrades the six primal crystals, in the original's order (0, 2, 4, then 1, 3, 5).
cry = {p: crystal(p) for p in PRIMALS}
infusion('focus_animation', 'focus_animation', [('humanus', 64), ('motus', 64), ('spiritus', 64), ('fabrico', 64)], it('primordial_pearl'),
         [it('mechanism_simple'), it(f'{NS}:blood_syringe'), cry['aer'], cry['ignis'], cry['ordo'],
          it('mechanism_simple'), it(f'{NS}:blood_syringe'), cry['terra'], cry['aqua'], cry['perditio']],
         10, None, result_obj=focus_result('focus_animation', preset))
print('H2 golem data done')

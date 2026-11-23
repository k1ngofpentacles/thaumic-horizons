"""H5 cycle 1 (lane C): the Injector, Blast Phials, Alchemite and the Liquefaction / Disintegration / Illumination foci. Writes the three
spell parts, the block tags that classify what Liquefaction melts, the enchantable tags that let the injector take bow enchantments,
the research entries (original cells) and their recipes, models, blockstates, loot and art (original LGPL art for the injector and the
phial; the alchemite faces, the injector GUI and the three focus icons are drawn here, the originals being TNT/TC4-derived).
Run from the module root (via gen_all.py). Lang: lang_h5_tools.py. Set TH_ORIGINAL_JAR when the module is not in mods/thaumic-horizons."""
import math, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

def opt(i):
    return {'id': i, 'required': False}

# ---------------------------------------------------------------- spell parts
def setting(part, key, lo, hi, default, complexity, vis=None, labels=None):
    s = {'key': key, 'min': lo, 'max': hi, 'name': f'spell.{NS}.setting.{key}', 'default': default, 'complexity': complexity}
    if vis is not None:
        s['vis'] = vis
    if labels:
        s['labels'] = [f'spell.{NS}.value.{part}.{key}.{v}' for v in labels]
    return s

# Costs: the original paid per block (0.40 ignis, 0.30 x3, 1.00 + 1.00) from the wand; the code pays those from the hotbar wands, so the
# parts only add a small channel cost on top of the Beam's.
w(f'data/{NS}/thaumaturge/spell_part/liquefaction.json', {
    'aspect': f'{T}:ignis', 'behavior': {'type': f'{NS}:liquefaction'}, 'color': 0xFF4444, 'complexity': 4, 'vis': 0.5,
    'icon': f'{NS}:textures/foci/liquefaction.png', 'research': {'entry': f'{NS}:focus_liquefaction'},
    'settings': [setting('liquefaction', 'potency', 0, 3, 0, 3.0, vis=0.5),
                 setting('liquefaction', 'nuggets', 0, 3, 0, 2.0, labels=['off', 'i', 'ii', 'iii']),
                 setting('liquefaction', 'purity', 0, 1, 0, 3.0, labels=['off', 'on']),
                 setting('liquefaction', 'enlarge', 0, 1, 0, 4.0, labels=['off', 'on'])]})
w(f'data/{NS}/thaumaturge/spell_part/disintegration.json', {
    'aspect': f'{T}:perditio', 'behavior': {'type': f'{NS}:disintegration'}, 'color': 0x7900BF, 'complexity': 4, 'vis': 0.5,
    'icon': f'{NS}:textures/foci/disintegration.png', 'research': {'entry': f'{NS}:focus_disintegration'},
    'settings': [setting('disintegration', 'potency', 0, 3, 0, 3.0, vis=0.5),
                 setting('disintegration', 'enervation', 0, 2, 0, 2.0, labels=['off', 'i', 'ii']),
                 setting('disintegration', 'enlarge', 0, 1, 0, 4.0, labels=['off', 'on'])]})
DYES = ['black', 'red', 'green', 'brown', 'blue', 'purple', 'cyan', 'silver', 'gray', 'pink', 'lime', 'yellow', 'light_blue', 'magenta',
        'orange', 'white']
w(f'data/{NS}/thaumaturge/spell_part/illumination.json', {
    'aspect': f'{T}:lux', 'behavior': {'type': f'{NS}:illumination'}, 'color': 0xDED614, 'complexity': 2, 'vis': 0.2,
    'icon': f'{NS}:textures/foci/illumination.png', 'research': {'entry': f'{NS}:focus_illumination'},
    'settings': [setting('illumination', 'colour', 0, 15, 11, 0.0, labels=DYES),
                 setting('illumination', 'solar', 0, 1, 0, 3.0, labels=['off', 'on'])]})

# ---------------------------------------------------------------- tags
def tag(path, values, folder='block'):
    w(f'data/{NS}/tags/{folder}/{path}.json', {'replace': False, 'values': values})

tag('liquefy/to_lava', ['minecraft:stone'])
tag('liquefy/to_water', ['#minecraft:ice'])
tag('liquefy/to_dirt', ['minecraft:grass_block'])
tag('liquefy/burns_away', ['#minecraft:leaves', '#minecraft:flowers', '#minecraft:saplings', '#minecraft:crops', 'minecraft:short_grass',
                           'minecraft:tall_grass', 'minecraft:fern', 'minecraft:large_fern', 'minecraft:dead_bush', 'minecraft:vine',
                           'minecraft:snow', 'minecraft:snow_block', 'minecraft:cobweb', 'minecraft:sugar_cane', 'minecraft:glow_lichen',
                           'minecraft:moss_carpet'])
# the injector is a bow for the enchanting rules (Power, Punch, Flame; Infinity is offered and does nothing, as the research says)
for t in ('bow', 'durability'):
    w(f'data/minecraft/tags/item/enchantable/{t}.json', {'replace': False, 'values': [f'{NS}:injector']})

# ---------------------------------------------------------------- research
# Original cells (col, row); concealed -> hidden. Parent mapping to Thaumaturge (mechanical): ESSENTIACRYSTAL -> essentia_crystalizer,
# BONEBOW -> base_infusion (the bow itself has no counterpart), FOCUSFIRE -> focus_elemental, FOCUSEXCAVATION -> focus_break,
# LIQUIDDEATH -> liquid_death.
entry('blast_phial', 6, 3, f'{NS}:blast_phial_blood', [f'{NS}:essentia_injection'], [('victus', 2), ('ignis', 2), ('perditio', 2)],
      [f'{NS}:arcane_workbench/blast_phial'], meta=['hidden'], complexity=1)
entry('injector', 8, 3, f'{NS}:injector', [f'{NS}:blast_phial', f'~{T}:base_infusion'], [('aversio', 3), ('machina', 3), ('volatus', 3)],
      [f'{NS}:infusion/injector'], meta=['hidden'], complexity=1)
entry('alchemite', 3, 6, f'{NS}:alchemite', [f'~{T}:essentia_crystalizer'],
      [('ignis', 2), ('perditio', 2), ('potentia', 4), ('vitreus', 4), ('permutatio', 2)], [f'{NS}:crucible/alchemite'], complexity=2)
entry('focus_illumination', -1, 6, f'focus:{NS}:illumination', [f'{T}:focus_elemental'], [('lux', 2), ('potentia', 2), ('praecantatio', 1)],
      [f'{NS}:crucible/focus_illumination'], meta=['hidden'], complexity=1)
entry('focus_liquefaction', 1, 8, f'focus:{NS}:liquefaction', [f'{NS}:focus_illumination', f'~{T}:focus_break'],
      [('ignis', 3), ('metallum', 3), ('permutatio', 2)], [f'{NS}:infusion/focus_liquefaction'], meta=['hidden'], complexity=2)
entry('focus_disintegration', 3, 8, f'focus:{NS}:disintegration', [f'{NS}:focus_liquefaction', f'{NS}:alchemite', f'~{T}:liquid_death'],
      [('praecantatio', 3), ('vitreus', 2), ('perditio', 3)], [f'{NS}:infusion/focus_disintegration'], meta=['hidden'], complexity=2)

# ---------------------------------------------------------------- recipes
# Blast phials: 4 glass phials + gunpowder + a blood syringe make 4 (original arcane shapeless; cost ignis 1, aqua 1, perditio 1).
arcane_shapeless('blast_phial', 'blast_phial', [it('phial')] * 4 + [it('minecraft:gunpowder'), it(f'{NS}:blood_syringe')],
                 [('ignis', 1), ('aqua', 1), ('perditio', 1)], 'blast_phial_blood', count=4)
# Injector: original central Bone Bow (no counterpart: a crossbow, the research text calls it "a modified crossbow"); Greatwood Planks,
# feather, Thaumium ingot, air shard; weapon 8, mechanism 8, flight 8, instability 2.
infusion('injector', 'injector', [('aversio', 8), ('machina', 8), ('volatus', 8)], it('minecraft:crossbow'),
         [it('plank_greatwood'), it('minecraft:feather'), it('ingot_thaumium'), crystal('aer')], 2, 'injector')
# Alchemite: crucible, catalyst TNT, energy 4, crystal 4, exchange 4.
crucible('alchemite', 'alchemite', [('potentia', 4), ('vitreus', 4), ('permutatio', 4)], it('minecraft:tnt'), 'alchemite')
add_item_aspects('injector', [('aversio', 5), ('machina', 5), ('volatus', 3)])
add_item_aspects('alchemite', [('potentia', 4), ('perditio', 4), ('permutatio', 2), ('praecantatio', 2), ('vitreus', 2)])

def preset(part, settings=None):
    leaf = {'part': f'{NS}:{part}'}
    if settings:
        leaf['settings'] = settings
    return {'style': 'channeled', 'root': {'part': f'{T}:origin', 'children': [
        {'part': f'{T}:beam', 'settings': {'range': 12}, 'children': [leaf]}]}}

# Illumination: original crucible with a glowstone block (light 12, energy 8, fire 8); the result is the ready focus (touch delivery).
w(f'data/{NS}/recipe/crucible/focus_illumination.json', {
    'type': f'{T}:crucible', 'aspects': aspects([('lux', 12), ('potentia', 8), ('ignis', 8)]), 'catalyst': it('minecraft:glowstone'),
    'research': gate('focus_illumination'),
    'result': focus_result('focus_illumination', {'style': 'instant', 'root': {'part': f'{T}:origin', 'children': [
        {'part': f'{T}:touch', 'children': [{'part': f'{NS}:illumination', 'settings': {'colour': 11}}]}]}})})
# Liquefaction: original central diamond; Fire focus, Salis Mundus, Excavation focus (the two foci have no item counterpart: an ignis
# crystal and a pickaxe stand in); fire 12, metal 8, exchange 4, instability 3.
infusion('focus_liquefaction', 'focus_liquefaction', [('ignis', 12), ('metallum', 8), ('permutatio', 4)], it('focus_1'),
         [it('minecraft:diamond'), it('salis_mundus'), crystal('ignis'), it('minecraft:iron_pickaxe')], 3, None,
         result_obj=focus_result('focus_liquefaction', preset('liquefaction')))
# Disintegration: original central Excavation focus; 2 buckets of Liquid Death, Primal Charm, Alumentum; entropy 32, magic 24,
# crystal 32, exchange 16, instability 7.
infusion('focus_disintegration', 'focus_disintegration', [('perditio', 32), ('praecantatio', 24), ('vitreus', 32), ('permutatio', 16)],
         it('focus_1'), [it('liquid_death_bucket'), it('primal_charm'), it('liquid_death_bucket'), it('alumentum')], 7, None,
         result_obj=focus_result('focus_disintegration', preset('disintegration')))

# ---------------------------------------------------------------- models, blockstates, loot
gen('injector')
gen('blast_phial_blood')
gen('blast_phial')   # grey art; tinted by the potion colour (client item colour)
w(f'assets/{NS}/models/item/alchemite.json', {'parent': f'{NS}:block/alchemite'})
w(f'assets/{NS}/models/block/alchemite.json', {
    'parent': 'minecraft:block/cube_bottom_top',
    'textures': {'top': f'{NS}:block/alchemite_top', 'bottom': f'{NS}:block/alchemite_bottom', 'side': f'{NS}:block/alchemite_side'}})
block_state_simple('alchemite')
drop_self_loot('alchemite')
# light orbs: no model of their own (the block is invisible; wisps are particles); the blockstate needs one model for the particle texture
w(f'assets/{NS}/models/block/light_orb.json', {'textures': {'particle': f'{NS}:block/alchemite_top'}})
for name in ('light_orb', 'light_orb_solar'):
    w(f'assets/{NS}/blockstates/{name}.json', {'variants': {f'colour={i}': {'model': f'{NS}:block/light_orb'} for i in range(16)}})

# ---------------------------------------------------------------- art
copy_from_jar({'textures/items/injector.png': 'item/injector.png', 'textures/items/phialBlood.png': 'item/blast_phial_blood.png'})
if jar() is not None:
    pw, ph, ppx = read_png(jar_read('textures/items/phialBlood.png'))
    grey = []
    for (r_, g_, b_, a_) in ppx:
        l = min(255, int((0.3 * r_ + 0.59 * g_ + 0.11 * b_) * 1.9))
        grey.append((l, l, l, a_))
    write_png(os.path.join(A, 'textures/item/blast_phial.png'), pw, ph, grey)

def noise(x, y, s):
    return ((x * 73856093) ^ (y * 19349663) ^ (s * 83492791)) % 97 / 97.0

def shade(c, k):
    return tuple(max(0, min(255, int(v * k))) for v in c) + (255,)

def alch(kind):
    base = (92, 52, 142)
    px = []
    for y in range(16):
        for x in range(16):
            k = 0.86 + 0.28 * noise(x, y, 3)
            c = shade(base, k)
            if kind == 'side':
                if 5 <= y <= 10:
                    c = shade((140, 98, 200), 0.9 + 0.2 * noise(x, y, 4))
                    if y in (5, 10):
                        c = shade((70, 38, 110), 1.0)
                    elif x in (3, 4, 7, 8, 11, 12) and 6 <= y <= 9:
                        c = (120, 235, 255, 255) if (x % 4 == 3 and y in (6, 7)) or (x % 4 == 0 and y in (8, 9)) else (60, 170, 215, 255)
            elif kind == 'top':
                if 4 <= x <= 11 and 4 <= y <= 11:
                    c = shade((70, 38, 110), 0.9 + 0.2 * noise(x, y, 6))
                if x in (7, 8) and y in (7, 8):
                    c = (255, 190, 70, 255)
            else:
                c = shade((70, 40, 108), k)
            if x in (0, 15) or y in (0, 15):
                c = shade((55, 30, 88), 1.0)
            px.append(c)
    return px

for kind in ('side', 'top', 'bottom'):
    write_png(os.path.join(A, f'textures/block/alchemite_{kind}.png'), 16, 16, alch(kind))

# the three focus icons (white on clear, 32 x 32, tinted by the part colour)
def icon(inside):
    SS = 4
    px = []
    for y in range(32):
        for x in range(32):
            hits = sum(1 for j in range(SS) for i in range(SS) if inside(x + (i + 0.5) / SS, y + (j + 0.5) / SS))
            a = hits * 255 // (SS * SS)
            px.append((255, 255, 255, a) if a else (0, 0, 0, 0))
    return px

def tri(px_, py_, a, b, c):
    def s(p, q, r): return (p[0] - r[0]) * (q[1] - r[1]) - (q[0] - r[0]) * (p[1] - r[1])
    d1, d2, d3 = s((px_, py_), a, b), s((px_, py_), b, c), s((px_, py_), c, a)
    return not ((d1 < 0 or d2 < 0 or d3 < 0) and (d1 > 0 or d2 > 0 or d3 > 0))

def flame(x, y):
    outer = (x - 16) ** 2 + (y - 21) ** 2 <= 9 ** 2 or tri(x, y, (16, 3), (7.6, 18), (24.4, 18))
    inner = (x - 16) ** 2 + (y - 22.5) ** 2 <= 4.5 ** 2 or tri(x, y, (16, 14), (11.5, 22), (20.5, 22))
    return outer and not inner

def shards(x, y):
    d = abs(x - 16) + abs(y - 16) <= 6.5
    out = False
    for ang in range(0, 360, 60):
        cx, cy = 16 + 11 * math.cos(math.radians(ang)), 16 + 11 * math.sin(math.radians(ang))
        out = out or abs(x - cx) + abs(y - cy) <= 2.6
    return d or out

def sun(x, y):
    disc = (x - 16) ** 2 + (y - 16) ** 2 <= 6 ** 2
    ray = False
    for ang in range(0, 360, 45):
        a = math.radians(ang)
        dx, dy = math.cos(a), math.sin(a)
        t = (x - 16) * dx + (y - 16) * dy
        n = abs(-(x - 16) * dy + (y - 16) * dx)
        ray = ray or (9 <= t <= 14 and n <= 1.4)
    return disc or ray

write_png(os.path.join(A, 'textures/foci/liquefaction.png'), 32, 32, icon(flame))
write_png(os.path.join(A, 'textures/foci/disintegration.png'), 32, 32, icon(shards))
write_png(os.path.join(A, 'textures/foci/illumination.png'), 32, 32, icon(sun))

def gui():
    """176 x 191 on a 256 x 256 sheet: grey panel, the revolver plate with its seven chamber wells, then the inventory wells."""
    W = H = 256
    px = [(0, 0, 0, 0)] * (W * H)
    def put(x, y, c):
        if 0 <= x < W and 0 <= y < H:
            px[y * W + x] = c
    for y in range(191):
        for x in range(176):
            edge = x in (0, 175) or y in (0, 190)
            put(x, y, (60, 60, 66, 255) if edge else (198, 198, 198, 255))
    # plate
    cx, cy = 76, 47
    for y in range(0, 100):
        for x in range(20, 134):
            d = math.hypot(x - cx, y - cy)
            if d <= 48:
                k = 0.85 + 0.3 * (1 - d / 48)
                col = (int(62 * k), int(72 * k), int(118 * k), 255)
                if d >= 45:
                    col = (40, 44, 70, 255)
                if d <= 9:
                    col = (int(110 * k), int(70 * k), int(160 * k), 255)
                put(x, y, col)
    def well(sx, sy, deep):
        for y in range(sy - 1, sy + 17):
            for x in range(sx - 1, sx + 17):
                inner = sx <= x < sx + 16 and sy <= y < sy + 16
                put(x, y, (139, 139, 139, 255) if inner and not deep else ((24, 24, 30, 255) if inner else (55, 55, 55, 255)))
    for (sx, sy) in ((73, 10), (99, 20), (107, 47), (92, 70), (64, 72), (45, 51), (49, 24)):
        well(sx, sy, True)
    for row in range(3):
        for col in range(9):
            well(8 + 18 * col, 108 + 18 * row, False)
    for col in range(9):
        well(8 + 18 * col, 166, False)
    return W, H, px

gw, gh, gpx = gui()
write_png(os.path.join(A, 'textures/gui/injector.png'), gw, gh, gpx)
print('H5 tools data done')

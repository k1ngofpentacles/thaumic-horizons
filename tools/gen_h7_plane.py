"""H7-2: the pocket plane. Writes the aspect weight table (decision 1a), the dimension and its type, the plane blocks (Planar Boundary, Dust,
Brain and the six primal Infused Stones, decision 2a) with models, blockstates, loot and own art, the Pocket Plane research entry (warp 4), and
the item aspects. Lang: lang_h7_plane.py. Run from the module root via gen_all.py (after gen_h7_rift.py).

The weight table maps each of the host's aspects to the original's Thaumcraft 4 terms (the plane formulas read the terms). Host aspects that
carry two or more terms (the project table collapses eighteen terms onto nine aspects) are split by partial weights summing to 1, so the
total is preserved: motus -> Motion 0.6 + Travel 0.4, victus -> Life 0.65 + Heal 0.35, aer -> Air 0.9 + Weather 0.1,
aqua -> Water 0.9 + Slime 0.1, fabrico -> Craft 0.8 + Cloth 0.2, herba -> Plant 0.4 + Tree 0.3 + Crop 0.2 + Harvest 0.1, desiderium -> Hunger 0.5
+ Greed 0.5, instrumentum -> Tool 0.5 + Mine 0.5, mortuus -> Death 0.8 + Poison 0.2, alkimia -> Poison. Flesh is read straight from Forbidden
Magic's Corpus (user, 2026-11-24: the earlier bestia/mortuus Flesh shares of 0.25 each were removed once Corpus existed, so Flesh is not counted
twice). Tuning the table changes no code."""
import math, os, random, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

# ---------------------------------------------------------------- the weight table (host aspect -> term weights)
TABLE = {
    'aer': {'air': 0.9, 'weather': 0.1},   # PW-3 (user, 2026-12-01)
    'terra': {'earth': 1.0},
    'ignis': {'fire': 1.0},
    'aqua': {'water': 0.9, 'slime': 0.1},  # PW-3
    'ordo': {'order': 1.0},
    'perditio': {'entropy': 1.0},
    'auram': {'aura': 1.0},
    'bestia': {'beast': 1.0},
    'fabrico': {'craft': 0.8, 'cloth': 0.2},
    'vitreus': {'crystal': 1.0},
    'tenebrae': {'darkness': 1.0},
    'alienis': {'eldritch': 1.0},
    'potentia': {'energy': 1.0},
    'permutatio': {'exchange': 1.0},
    'volatus': {'flight': 1.0},
    'praecantatio': {'magic': 1.0},
    'machina': {'mechanism': 1.0},
    'metallum': {'metal': 1.0},
    'cognitio': {'mind': 1.0},
    'sensus': {'senses': 1.0},
    'spiritus': {'soul': 1.0},
    'vitium': {'taint': 1.0},
    'vinculum': {'trap': 1.0},
    'vacuos': {'void': 1.0},
    'aversio': {'weapon': 1.0},
    'lux': {'light': 1.0},
    'gelum': {'cold': 1.0},
    'exanimis': {'undead': 1.0},
    'humanus': {'man': 1.0},
    'praemunio': {'armor': 1.0},
    'motus': {'motion': 0.6, 'travel': 0.4},
    'mortuus': {'death': 0.8, 'poison': 0.2},
    'victus': {'life': 0.65, 'heal': 0.35},
    'herba': {'plant': 0.4, 'tree': 0.3, 'crop': 0.2, 'harvest': 0.1},
    'desiderium': {'hunger': 0.5, 'greed': 0.5},
    'instrumentum': {'tool': 0.5, 'mine': 0.5},
    'alkimia': {'poison': 1.0},
    CORPUS: {'flesh': 1.0},   # Forbidden Magic's Corpus = TC4 Flesh, the only source of Flesh
}
for k, v in TABLE.items():
    assert abs(sum(v.values()) - 1.0) < 1e-9, k
w(f'data/{NS}/plane_terms/aspect_terms.json', TABLE)
# The presence gate (PW-2, per term): a term that only ever appears as a split's extra share counts as present for binary features only
# from this share of the total. The gated set is derived in Java (TermGates) from the table above. Not in plane_terms/ (that directory
# is merged as aspect tables).
w(f'data/{NS}/plane_gates/term_gates.json', {'default': 0.05, 'terms': {'cloth': 0.02}})

# ---------------------------------------------------------------- dimension and type
BIOMES = ['minecraft:the_void', 'minecraft:plains', 'minecraft:savanna', 'minecraft:jungle', 'minecraft:desert', 'minecraft:taiga',
          'minecraft:snowy_plains', f'{T}:tainted_lands', f'{T}:eerie', f'{T}:magical_forest']
w(f'data/{NS}/dimension_type/pocket_plane.json', {
    'ultrawarm': False, 'natural': False, 'coordinate_scale': 1.0, 'has_skylight': False, 'has_ceiling': False, 'ambient_light': 0.3,
    'fixed_time': 18000, 'piglin_safe': False, 'bed_works': False, 'respawn_anchor_works': False, 'has_raids': False, 'logical_height': 256,
    'min_y': 0, 'height': 256, 'infiniburn': '#minecraft:infiniburn_overworld', 'effects': f'{NS}:pocket_plane',
    'monster_spawn_light_level': 0, 'monster_spawn_block_light_limit': 0})
w(f'data/{NS}/dimension/pocket_plane.json', {
    'type': f'{NS}:pocket_plane', 'generator': {'type': f'{NS}:pocket_plane', 'palette': BIOMES}})

# ---------------------------------------------------------------- research: Pocket Plane (original cell 18,8, complexity 4, warp 4)
entry('pocket_plane', 18, 8, f'{NS}:planar_boundary', [f'{NS}:planar_rift', f'~{T}:primordial_pearl'],
      [('motus', 24), ('vacuos', 21), ('fabrico', 18), ('auram', 15), ('machina', 21), ('alienis', 6), ('praecantatio', 6), ('cognitio', 3)],
      [f'{NS}:infusion/planar_keystone_from_pocket_plane'], warp=4, meta=['hidden', 'spiky'], complexity=3)  # H7-4 adds the blank keystone page; original complexity 4; the host caps it at 3

# ---------------------------------------------------------------- blocks: models, blockstates, loot
BLOCKS_PLAIN = ['planar_boundary', 'brain'] + [f'infused_stone_{p}' for p in ('aer', 'terra', 'ignis', 'aqua', 'ordo', 'perditio')]
for name in BLOCKS_PLAIN:
    w(f'assets/{NS}/models/block/{name}.json', {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'{NS}:block/{name}'}})
    w(f'assets/{NS}/models/item/{name}.json', {'parent': f'{NS}:block/{name}'})
    block_state_simple(name)
w(f'assets/{NS}/models/block/dust.json', {'textures': {'side': f'{NS}:block/dust', 'particle': f'{NS}:block/dust'},
                                         'elements': [box([0, 0, 0], [16, 14, 16])]})
w(f'assets/{NS}/models/item/dust.json', {'parent': f'{NS}:block/dust'})
block_state_simple('dust')
drop_self_loot('dust')

PRIMAL_CRYSTALS = ['aer', 'terra', 'ignis', 'aqua', 'ordo', 'perditio']
SILK = {'condition': 'minecraft:match_tool', 'predicate': {'predicates': {'minecraft:enchantments': [
    {'enchantments': 'minecraft:silk_touch', 'levels': {'min': 1}}]}}}
for p in PRIMAL_CRYSTALS:
    name = f'infused_stone_{p}'
    w(f'data/{NS}/loot_table/blocks/{name}.json', {
        'type': 'minecraft:block', 'random_sequence': f'{NS}:blocks/{name}',
        'pools': [{'rolls': 1.0, 'bonus_rolls': 0.0, 'entries': [{'type': 'minecraft:alternatives', 'children': [
            {'type': 'minecraft:item', 'name': f'{NS}:{name}', 'conditions': [SILK]},
            {'type': 'minecraft:item', 'name': f'{T}:essentia_crystal', 'conditions': [{'condition': 'minecraft:survives_explosion'}],
             'functions': [
                 {'function': 'minecraft:set_components', 'components': {f'{T}:crystal_aspect': {'aspect': f'{T}:{p}'}}},
                 {'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': 1.0, 'max': 3.0}},
                 {'function': 'minecraft:apply_bonus', 'enchantment': 'minecraft:fortune', 'formula': 'minecraft:ore_drops'}]}]}]}]})
w(f'data/{NS}/loot_table/blocks/brain.json', {
    'type': 'minecraft:block', 'random_sequence': f'{NS}:blocks/brain',
    'pools': [{'rolls': 1.0, 'bonus_rolls': 0.0, 'conditions': [{'condition': 'minecraft:survives_explosion'}], 'entries': [
        {'type': 'minecraft:item', 'name': f'{T}:brain', 'functions': [
            {'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': 2.0, 'max': 3.0}}]}]}]})
w('data/minecraft/tags/block/mineable/pickaxe.json', {'replace': False, 'values': [f'{NS}:infused_stone_{p}' for p in PRIMAL_CRYSTALS]})
w('data/minecraft/tags/block/mineable/shovel.json', {'replace': False, 'values': [f'{NS}:dust']})
# Dust's collision top is 14/16, so vanilla snow layers (laid by a cold plane's dressSurface) could not survive on it and popped in a cascade.
w('data/minecraft/tags/block/snow_layer_can_survive_on.json', {'replace': False, 'values': [f'{NS}:dust']})
w('data/minecraft/tags/block/mineable/hoe.json', {'replace': False, 'values': [f'{NS}:brain']})

for item, aspects_ in (('planar_boundary', [('vacuos', 8), ('vinculum', 8)]), ('dust', [('perditio', 4)]), ('brain', [('cognitio', 8), (CORPUS, 8)])):
    add_item_aspects(item, aspects_)
for p, asp_ in zip(PRIMAL_CRYSTALS, PRIMAL_CRYSTALS):
    add_item_aspects(f'infused_stone_{p}', [(asp_, 8), ('terra', 4)] if asp_ != 'terra' else [('terra', 12)])

# ---------------------------------------------------------------- art (all drawn here)
def save(path, wid, hei, px):
    write_png(os.path.join(A, 'textures', path), wid, hei, px)

def shade(c, f):
    return (max(0, min(255, int(c[0] * f))), max(0, min(255, int(c[1] * f))), max(0, min(255, int(c[2] * f))), 255)

def stone_texture(seed, vein, big=False):
    """Grey stone with clustered crystal flecks in the primal's colour."""
    rnd = random.Random(seed)
    px = []
    for y in range(16):
        for x in range(16):
            f = 0.78 + rnd.random() * 0.28
            px.append(shade((118, 118, 124), f))
    centres = [(rnd.randrange(2, 14), rnd.randrange(2, 14)) for _ in range(4 if big else 3)]
    for cx, cy in centres:
        for dy in range(-2, 3):
            for dx in range(-2, 3):
                d = abs(dx) + abs(dy)
                if d <= 2 and rnd.random() < (0.95 if d == 0 else 0.7 if d == 1 else 0.35):
                    x, y = cx + dx, cy + dy
                    if 0 <= x < 16 and 0 <= y < 16:
                        px[y * 16 + x] = shade(vein, 0.7 + rnd.random() * 0.55)
    return px

VEINS = {'aer': (255, 240, 120), 'terra': (96, 200, 40), 'ignis': (255, 100, 30), 'aqua': (60, 210, 250), 'ordo': (225, 222, 245), 'perditio': (70, 50, 90)}
for i, (p, c) in enumerate(VEINS.items()):
    save(f'block/infused_stone_{p}.png', 16, 16, stone_texture(100 + i, c))

def dust_texture():
    rnd = random.Random(7)
    px = []
    for y in range(16):
        for x in range(16):
            f = 0.82 + rnd.random() * 0.3 + (0.08 if (x + y * 3) % 7 == 0 else 0.0)
            px.append(shade((196, 178, 150), f))
    return px

def brain_texture():
    """Pink folds: darker curved grooves over a rose base."""
    rnd = random.Random(21)
    px = []
    for y in range(16):
        for x in range(16):
            fold = math.sin(x * 0.9 + math.sin(y * 0.7) * 2.2) + math.sin(y * 1.1 + x * 0.4)
            f = 0.82 + 0.16 * fold + rnd.random() * 0.06
            px.append(shade((226, 128, 146), f))
    return px

def boundary_frames(n=8):
    """Planar Boundary: a deep violet void with slow motes drifting upward; n frames stacked for the mcmeta animation."""
    out = []
    for fr in range(n):
        rnd = random.Random(5)
        px = []
        motes = [(rnd.randrange(16), rnd.randrange(16), rnd.random()) for _ in range(9)]
        for y in range(16):
            for x in range(16):
                v = 0.5 + 0.5 * math.sin(x * 0.7 + fr * 0.8 + math.sin(y * 0.5 + fr * 0.4))
                px.append((int(10 + 16 * v), int(4 + 8 * v), int(28 + 40 * v), 255))
        for mx, my, ph in motes:
            y = (my - fr * (1 + int(ph * 2))) % 16
            px[y * 16 + mx] = (150 + int(90 * ph), 110, 255, 255)
            px[((y + 1) % 16) * 16 + mx] = (70, 50, 140, 255)
        out.extend(px)
    return out

# Dust look: 'tan' = the 0.6.0 redraw (shipped); 'mid' = the grey-brown candidate in dust_look.py (Looks page, 2026-12-01; the user picks)
# 'original_mid' = the original's pattern on the middle candidate's colours (user, 2026-12-01; shipped);
# 'original_ours' = the same pattern on the old tan
DUST_LOOK = 'original_mid'
if DUST_LOOK == 'mid':
    from dust_look import dust_mid
    _dust = dust_mid()
elif DUST_LOOK == 'original_ours':
    from dust_look import dust_original_ours
    _dust = dust_original_ours()
elif DUST_LOOK == 'original_mid':
    from dust_look import dust_original_mid
    _dust = dust_original_mid()
else:
    _dust = dust_texture()
save('block/dust.png', 16, 16, _dust)
save('block/brain.png', 16, 16, brain_texture())
save('block/planar_boundary.png', 16, 16 * 8, boundary_frames(8))
w(f'assets/{NS}/textures/block/planar_boundary.png.mcmeta', {'animation': {'frametime': 2}})
print('H7-2 plane data done')

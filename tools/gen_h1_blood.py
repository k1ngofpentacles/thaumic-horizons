"""H1 cycle 2 (lane A): Blood Alchemy and Shard Transmutation. Research entries (essentia_injection, shard_trans), the
syringe arcane recipe, the Seroconverter infusion, the six shard crucible recipes, item/block models, textures, aspects, the
Seroconverter input tag and the syringe affinity table (parsed from the original TileBloodInfuser source).
Run from the module root (via gen_all.py, after gen_h1_data.py). Lang: lang_h1_blood.py."""
import os, re, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

ORIG_SRC = os.environ.get('TH_ORIGINAL_SRC', '../../reference/src/ThaumicHorizons-1.9.0/com/kentington/thaumichorizons/common/tiles/TileBloodInfuser.java')

# ---------------------------------------------------------------- the affinity table (original aspects -> Thaumaturge ids)
# Original constant -> Thaumaturge aspect. A Thaumaturge aspect takes the row of ONE original aspect; rows of the other
# original aspects that map to the same Thaumaturge aspect, or that have no counterpart, are dropped (listed in DROPPED,
# recorded in docs/agents/retro/h1-2-notes.md). HEAL (Sano) -> alkimia follows design J6 (Sano items carry Victus/Alkimia).
ASPECT_MAP = {
    'AIR': 'aer', 'EARTH': 'terra', 'FIRE': 'ignis', 'WATER': 'aqua', 'ORDER': 'ordo', 'ENTROPY': 'perditio',
    'VOID': 'vacuos', 'LIGHT': 'lux', 'MOTION': 'motus', 'COLD': 'gelum', 'CRYSTAL': 'vitreus', 'LIFE': 'victus',
    'DEATH': 'mortuus', 'ENERGY': 'potentia', 'EXCHANGE': 'permutatio', 'METAL': 'metallum', 'FLIGHT': 'volatus',
    'DARKNESS': 'tenebrae', 'SOUL': 'spiritus', 'HEAL': 'alkimia', 'ELDRITCH': 'alienis', 'MAGIC': 'praecantatio',
    'AURA': 'auram', 'TAINT': 'vitium', 'PLANT': 'herba', 'BEAST': 'bestia', 'UNDEAD': 'exanimis', 'MIND': 'cognitio',
    'SENSES': 'sensus', 'MAN': 'humanus', 'CRAFT': 'fabrico', 'MECHANISM': 'machina', 'TRAP': 'vinculum',
    'TOOL': 'instrumentum', 'WEAPON': 'aversio', 'ARMOR': 'praemunio', 'HUNGER': 'desiderium',
    'FLESH': CORPUS,   # TC4 Corpus: Forbidden Magic's aspect (a Horizons fallback pack defines it without FM)
}
# Original aspects that share their Thaumaturge aspect with another original aspect: the rows are merged per effect by MAX
# (user decision, H1 cycle 5; the primary row alone lost e.g. Lucrum's Vacuum 8).
COLLIDING = {'GREED': 'desiderium', 'CLOTH': 'fabrico', 'TRAVEL': 'motus'}
DROPPED = {  # original aspect -> why
    'POISON': 'no Venenum in Thaumaturge', 'SLIME': 'no Limus in Thaumaturge', 'TREE': 'no Arbor in Thaumaturge',
    'CROP': 'no Messis in Thaumaturge', 'HARVEST': 'no Meto in Thaumaturge', 'MINE': 'no Perfodio in Thaumaturge (Instrumentum carries haste)',
    'WEATHER': 'no Tempestas in Thaumaturge',
}
# Original potion variable -> mob effect id. None = a Horizons potion that arrives with H3 (kept under "deferred").
EFFECTS = {
    'speed': 'minecraft:speed', 'slow': 'minecraft:slowness', 'haste': 'minecraft:haste', 'fatigue': 'minecraft:mining_fatigue',
    'strength': 'minecraft:strength', 'health': 'minecraft:instant_health', 'harm': 'minecraft:instant_damage',
    'jump': 'minecraft:jump_boost', 'nausea': 'minecraft:nausea', 'regen': 'minecraft:regeneration',
    'resist': 'minecraft:resistance', 'fireres': 'minecraft:fire_resistance', 'water': 'minecraft:water_breathing',
    'invis': 'minecraft:invisibility', 'blind': 'minecraft:blindness', 'night': 'minecraft:night_vision',
    'hunger': 'minecraft:hunger', 'weak': 'minecraft:weakness', 'poison': 'minecraft:poison', 'wither': 'minecraft:wither',
    'hboost': 'minecraft:health_boost', 'satur': 'minecraft:saturation', 'taint': 'thaumaturge:flux_taint',
    'visBoost': 'thaumaturge:vis_exhaust',   # the original binds this variable to Config.potionVisExhaustID
    '21': 'minecraft:health_boost', '9': 'minecraft:nausea', '23': 'minecraft:saturation',   # literal ids used in the original
    # the Horizons potions of the vis cluster (H6-1, machine/MachineEffects): no longer deferred
    'visRegen': 'thaumichorizons:vis_generation', 'vacuum': 'thaumichorizons:item_vacuum', 'shock': 'thaumichorizons:static_shock',
    'synth': 'thaumichorizons:photosynthesis',
}
DEFERRED_NAMES = {}

def parse_table():
    if not os.path.exists(ORIG_SRC):
        print('original TileBloodInfuser source not found, affinity table not refreshed:', ORIG_SRC)
        return
    rows = {}; cur = None
    for line in open(ORIG_SRC, encoding='utf-8'):
        line = line.strip()
        if 'map = new HashMap' in line:
            cur = {}
        m = re.match(r'map\.put\((\w+),\s*(\d+)\);', line)
        if m and cur is not None:
            cur[m.group(1)] = int(m.group(2))
        m = re.match(r'this\.effectWeights\.put\(Aspect\.(\w+),\s*map\);', line)
        if m:
            rows[m.group(1)] = cur; cur = None
    unknown = [a for a in rows if a not in ASPECT_MAP and a not in DROPPED and a not in COLLIDING]
    assert not unknown, f'unmapped original aspects: {unknown}'
    out = {}; deferred = {}
    for orig, tt in sorted(ASPECT_MAP.items(), key=lambda kv: kv[1]):
        eff = {}; defer = {}
        for src in [orig] + [c for c, t in COLLIDING.items() if t == tt]:
            for var, wt in rows[src].items():
                assert var in EFFECTS, f'unknown potion variable {var} in {src}'
                if EFFECTS[var] is None:
                    defer[DEFERRED_NAMES[var]] = max(wt, defer.get(DEFERRED_NAMES[var], 0))
                else:
                    eff[EFFECTS[var]] = max(wt, eff.get(EFFECTS[var], 0))
        out[asp(tt)] = eff
        if defer:
            deferred[asp(tt)] = defer
    w(f'data/{NS}/tables/syringe_affinity.json', {
        '_comment': 'Generated by tools/gen_h1_blood.py from the original TileBloodInfuser. aspects: aspect -> mob effect -> weight. '
                    'An injection takes (essentia + 1) / 2 effects of highest summed weight; amplifier = weight / 30, duration = 100 x weight ticks.',
        'amplifier_divisor': 30, 'duration_per_weight': 100, 'max_essentia': 8,
        'aspects': out, 'deferred': deferred})
    print(f'affinity table: {len(out)} aspects, {sum(len(v) for v in out.values())} effect weights')

parse_table()

# ---------------------------------------------------------------- research
# Blood Alchemy: original cell (6, 1), parents meatGrowth + hidden THAUMATORIUM / INFUSION; warp 1.
entry('essentia_injection', 6, 1, f'{NS}:blood_syringe', [f'{NS}:meat_growth', f'~{T}:thaumatorium', f'~{T}:infusion'],
      [('victus', 4), ('humanus', 2), ('permutatio', 2), ('praecantatio', 2)],
      [f'{NS}:arcane_workbench/warded_syringe', f'{NS}:infusion/seroconverter'], warp=1, complexity=3)
# Shard Transmutation: original cell (1, 2), no original parents; Thaumaturge needs one, so base_alchemy as for alcheponics.
SHARD_TARGETS = ['aer', 'terra', 'ignis', 'aqua', 'ordo', 'perditio']
entry('shard_trans', 1, 2, f'{T}:essentia_crystal', [f'{T}:base_alchemy'],
      [('permutatio', 4), ('vitreus', 4)] + [(a, 2) for a in SHARD_TARGETS],
      [f'{NS}:crucible/shard_trans_{a}' for a in SHARD_TARGETS], complexity=2)

# ---------------------------------------------------------------- recipes
# Warded Syringe: arcane, glass phial over iron nugget; cost aqua 1 + ordo 1 (TC4 amounts through arcane_costs).
arcane_shaped('warded_syringe', 'essentia_injection', ['P', 'N'], {'P': it('phial'), 'N': it('minecraft:iron_nugget')},
              [('aqua', 1), ('ordo', 1)], 'warded_syringe')
# Seroconverter: infusion, crucible centre; comparator, alchemical construct, essentia buffer, alchemical construct.
infusion('seroconverter', 'essentia_injection', [('humanus', 8), ('permutatio', 8), ('victus', 16), ('praecantatio', 16)],
         it('crucible'), [it('minecraft:comparator'), it('alchemical_construct'), it('tube_buffer'), it('alchemical_construct')], 4, 'seroconverter')
# Shard Transmutation (as the original, H6-1): a Balanced Shard (item tag c:balanced_shards) + permutatio 1 + 2 of the target -> the target's crystal.
for a in SHARD_TARGETS:
    w(f'data/{NS}/recipe/crucible/shard_trans_{a}.json', {
        'type': f'{T}:crucible', 'aspects': aspects([(a, 2), ('permutatio', 1)]),
        'catalyst': {'tag': 'c:balanced_shards'},
        'research': gate('shard_trans'),
        'result': {'count': 1, 'id': f'{T}:essentia_crystal', 'components': {f'{T}:crystal_aspect': {'aspect': asp(a), 'amount': 1}}}})

# ---------------------------------------------------------------- items: models, art, aspects
# Flat icons from the original (LGPL); the original's 3D syringe model is not ported (flat items).
for n in ('warded_syringe', 'blood_syringe', 'blood_sample'):
    gen(n)
# The injection icon is the grey syringe, tinted by the potion colour (client item colour handler).
gen('injection', tex='syringe_injection')
copy_from_jar({'textures/items/syringeEmpty.png': 'item/warded_syringe.png',
               'textures/items/syringeBlood.png': 'item/blood_syringe.png',
               'textures/items/syringe.png': 'item/syringe_injection.png'})
# the blood sample shares the blood syringe icon
import shutil
shutil.copyfile(os.path.join(A, 'textures/item/blood_syringe.png'), os.path.join(A, 'textures/item/blood_sample.png'))
add_item_aspects('warded_syringe', [('vitreus', 1), ('metallum', 1)])
add_item_aspects('blood_syringe', [('vitreus', 1), ('metallum', 1), ('humanus', 1)])
add_item_aspects('injection', [('vitreus', 1), ('metallum', 1), ('humanus', 1)])
add_item_aspects('blood_sample', [('vitreus', 1), ('metallum', 1), ('bestia', 1)])
add_item_aspects('seroconverter', [('machina', 5), ('victus', 5), ('humanus', 5)])

# Items the Seroconverter takes in its input slot. The blast phial (H5) is accepted by id when it is registered.
w(f'data/{NS}/tags/item/seroconverter_input.json', {'replace': False, 'values': [
    f'{NS}:blood_syringe', {'id': f'{NS}:blast_phial_blood', 'required': False}]})

# ---------------------------------------------------------------- the Seroconverter: block models (no block entity renderer)
# Geometry of the original ModelBloodInfuser / ModelSyringe (1.7.10 model space: y down, rendered rotated 180 about X for the
# body, 90 about Z with an offset for the syringe) converted to block-model pixels. UVs follow the ModelBox unfolding.
def mbox(u, v, size, frm, to, texture, face_map):
    """One element with the ModelBox UV unfolding for a box of size (w, h, d) textured from (u, v) on a 64x64 texture
    (block-model UVs are 0-16, so pixels are scaled by 16/64). face_map: model face -> world face."""
    wd, ht, dp = size
    k = 16 / 64
    def f(x0, y0, x1, y1): return {'uv': [x0 * k, y0 * k, x1 * k, y1 * k], 'texture': texture}
    quads = {'px': f(u + dp + wd, v + dp, u + 2 * dp + wd, v + dp + ht), 'nx': f(u, v + dp, u + dp, v + dp + ht),
             'ny': f(u + dp, v, u + dp + wd, v + dp), 'py': f(u + dp + wd, v, u + dp + 2 * wd, v + dp),
             'nz': f(u + dp, v + dp, u + dp + wd, v + dp + ht), 'pz': f(u + 2 * dp + wd, v + dp, u + 2 * dp + 2 * wd, v + dp + ht)}
    return {'from': frm, 'to': to, 'faces': {face_map[m]: q for m, q in quads.items()}}

# model face -> world face. Body: rotated 180 about X (y and z flip). Syringe: rotated 90 about Z ((x, y) -> (-y, x)).
BODY_FACES = {'px': 'east', 'nx': 'west', 'ny': 'up', 'py': 'down', 'nz': 'south', 'pz': 'north'}
SYRINGE_FACES = {'px': 'up', 'nx': 'down', 'ny': 'east', 'py': 'west', 'nz': 'north', 'pz': 'south'}

def body_elements():
    # (texOffs u, v), model size (w, h, d), model position (x, y, z); world px = (8 + x, 24 - y - h, 8 - z - d)
    parts = [((0, 0), (16, 10, 16), (-8, 14, -8)), ((0, 32), (6, 6, 6), (-3, 8, -3)),
             ((0, 48), (2, 2, 3), (-1, 9, 3)), ((0, 54), (2, 3, 2), (-1, 11, 4)),
             ((0, 48), (2, 2, 3), (-1, 9, -6)), ((0, 54), (2, 3, 2), (-1, 11, -6)),
             ((0, 48), (3, 2, 2), (3, 9, -1)), ((0, 54), (2, 3, 2), (4, 11, -1)),
             ((0, 48), (3, 2, 2), (-6, 9, -1)), ((0, 54), (2, 3, 2), (-6, 11, -1))]
    out = []
    for (u, v), (wd, ht, dp), (x, y, z) in parts:
        frm = [8 + x, 24 - y - ht, 8 - z - dp]
        out.append(mbox(u, v, (wd, ht, dp), frm, [frm[0] + wd, frm[1] + ht, frm[2] + dp], '#body', BODY_FACES))
    return out

def syringe_elements():
    # Placed at (1.90625, 0.75, 0.46875) blocks: world px = (30.5 - y, 12 + x, 7.5 + z) from model (x, y, z).
    parts = [((0, 0), (9, 3, 3), (-3, 21, -1)), ((25, 0), (4, 1, 1), (-7, 22, 0)),
             ((0, 8), (1, 1, 1), (6, 22, 0)), ((0, 12), (1, 3, 3), (7, 21, -1))]
    out = []
    for (u, v), (wd, ht, dp), (x, y, z) in parts:
        frm = [30.5 - (y + ht), 12 + x, 7.5 + z]
        out.append(mbox(u, v, (wd, ht, dp), frm, [frm[0] + ht, frm[1] + wd, frm[2] + dp], '#syringe', SYRINGE_FACES))
    return out

w(f'assets/{NS}/models/block/seroconverter.json', {
    'textures': {'body': f'{NS}:block/seroconverter', 'particle': 'minecraft:block/iron_block'},
    'elements': body_elements()})
w(f'assets/{NS}/models/block/seroconverter_syringe.json', {
    'textures': {'body': f'{NS}:block/seroconverter', 'syringe': f'{NS}:block/seroconverter_syringe', 'particle': 'minecraft:block/iron_block'},
    'elements': body_elements() + syringe_elements()})
w(f'assets/{NS}/blockstates/seroconverter.json', {'variants': {
    'has_syringe=false': {'model': f'{NS}:block/seroconverter'}, 'has_syringe=true': {'model': f'{NS}:block/seroconverter_syringe'}}})
w(f'assets/{NS}/models/item/seroconverter.json', {'parent': f'{NS}:block/seroconverter'})
drop_self_loot('seroconverter')
copy_from_jar({'textures/models/bloodinfuser.png': 'block/seroconverter.png', 'textures/gui/guibloodinfuser.png': 'gui/seroconverter.png'})
# the original syringe model texture is 64x32; pad it to 64x64 so both models share the 64x64 UV scale
if jar() is not None:
    sw, sh, spx = read_png(jar_read('textures/models/syringe.png'))
    assert (sw, sh) == (64, 32)
    write_png(os.path.join(A, 'textures/block/seroconverter_syringe.png'), 64, 64, spx + [(0, 0, 0, 0)] * (64 * 32))
print('H1 blood data done')

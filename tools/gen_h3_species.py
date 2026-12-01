"""H3-1 (species infusions: cow, sheep, pig, chicken): research entries (cow_infusion, sheep_infusion, chicken_infusion, pig_infusion,
sheeder_infusion at the original cells), the ten species creature_infusion recipes with their research display infusions, the
chocolate recipes, the golden egg smelting, loot tables, entity scan aspects, models, blockstate and the original art (LGPL).
Run from the module root via gen_all.py (after gen_h1_ritual.py; the lang is lang_h3_species.py via gen_lang.py).

TC4 aspects map as in the rest of the port (TtAspects.CONCEPTS): earth -> terra, fire -> ignis, hunger and greed -> desiderium,
taint -> vitium, plant -> herba, darkness -> tenebrae, slime -> aqua, cloth -> fabrico, tool -> instrumentum, senses -> sensus,
heal -> victus, poison -> mortuus + alkimia (split in two, as the H1 table). Amounts and instability are the original
critterRecipes numbers, raw (the vat uses them as they are). Entity scan aspects are the original numbers x 2.5 (Thaumaturge's scale).
TC4 shards are essentia crystals of the same primal (decision J8)."""
import sys, os
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

CHOC_BUCKET = it(f'{NS}:chocolate_bucket')


def merge(pairs):
    """Aspect pairs with duplicates summed, order kept."""
    out = {}
    for a, n in pairs:
        out[a] = out.get(a, 0) + n
    return list(out.items())


# ---------------------------------------------------------------- the species recipes (facts 2)
# name: (research, input type, output type, spawn egg shown on the page, TC4 instability, aspects, components)
SPECIES = {
    'ore_boar': ('pig_infusion', 'minecraft:pig', f'{NS}:ore_boar', f'{NS}:ore_boar_spawn_egg', 4,
                 [('terra', 8), ('desiderium', 8), ('metallum', 16), ('ignis', 8)],
                 [it('minecraft:furnace'), crystal('ignis'), crystal('perditio'), crystal('terra')]),
    'taintfeeder': ('pig_infusion', 'minecraft:pig', f'{NS}:taintfeeder', f'{NS}:taintfeeder_spawn_egg', 6,
                    [('vitium', 6), ('victus', 8), ('herba', 8), ('desiderium', 16)],
                    [it('ethereal_bloom'), it('log_silverwood'), it('jar_void'), it('log_silverwood')]),
    'scholar_chicken': ('chicken_infusion', 'minecraft:chicken', f'{NS}:scholar_chicken', f'{NS}:scholar_chicken_spawn_egg', 2,
                        [('tenebrae', 4), ('aqua', 4), ('permutatio', 2)],
                        [it('minecraft:ink_sac'), it('minecraft:shears')]),
    'gold_chicken': ('chicken_infusion', 'minecraft:chicken', f'{NS}:gold_chicken', f'{NS}:gold_chicken_spawn_egg', 6,
                     [('desiderium', 8), ('metallum', 8), ('fabrico', 16)],
                     [it('minecraft:golden_apple'), it('alchemical_construct'), it('minecraft:golden_apple'), it('crucible')]),
    'mooshroom': ('cow_infusion', 'minecraft:cow', 'minecraft:mooshroom', 'minecraft:mooshroom_spawn_egg', 2,
                  [('herba', 8), ('bestia', 4)],
                  [it('minecraft:brown_mushroom'), it('minecraft:red_mushroom'), it('minecraft:brown_mushroom'), it('minecraft:red_mushroom')]),
    'chocolate_cow': ('cow_infusion', 'minecraft:cow', f'{NS}:chocolate_cow', f'{NS}:chocolate_cow_spawn_egg', 2,
                      [('desiderium', 4), ('permutatio', 2)],
                      [it('minecraft:cocoa_beans'), it('minecraft:sugar'), it('minecraft:cocoa_beans'), it('minecraft:sugar')]),
    'chromatic_sheep': ('sheep_infusion', 'minecraft:sheep', f'{NS}:chromatic_sheep', f'{NS}:chromatic_sheep_spawn_egg', 2,
                        [('sensus', 8), ('permutatio', 4)],
                        [it('minecraft:red_dye'), it('minecraft:lapis_lazuli'), it('minecraft:yellow_dye')]),
    'self_shearing_sheep': ('sheep_infusion', 'minecraft:sheep', f'{NS}:self_shearing_sheep', f'{NS}:self_shearing_sheep_spawn_egg', 2,
                            [('instrumentum', 8), ('fabrico', 4)],
                            [it('minecraft:shears'), it('minecraft:comparator')]),
    'sheeder_from_sheep': ('sheeder_infusion', 'minecraft:sheep', f'{NS}:sheeder', f'{NS}:sheeder_spawn_egg', 5,
                           [('fabrico', 32), ('permutatio', 8), ('mortuus', 4), ('alkimia', 4)],
                           [it('minecraft:cobweb'), it('minecraft:spider_eye'), it('minecraft:cobweb'), it('minecraft:spider_eye')]),
    'sheeder_from_spider': ('sheeder_infusion', 'minecraft:spider', f'{NS}:sheeder', f'{NS}:sheeder_spawn_egg', 5,
                            [('fabrico', 32), ('permutatio', 8), ('cognitio', 16)],
                            [it('brain'), {'tag': 'minecraft:wool'}, {'tag': 'minecraft:wool'}, {'tag': 'minecraft:wool'}]),
}

# ---- H3-2: cat, dog and horse lines (facts 2). TC4 mapping as part 1, plus: weapon -> aversio, light -> lux, order -> ordo,
# death -> mortuus, undead -> exanimis, trap -> vinculum, aura -> auram, energy -> potentia, magic -> praecantatio, air -> aer,
# water -> aqua, void -> vacuos, motion and travel -> motus, eldritch -> alienis. A 1.21 ocelot cannot be tamed, so the cat line
# takes the cat (the original's tame ocelot). Thaumaturge has no balanced shard: the Familiar's two take an order and an entropy
# crystal (design gap, reported). TC4 Lifter -> Thaumaturge's Arcane Levitator.
POTION = lambda p: {'type': 'neoforge:components', 'items': 'minecraft:potion', 'components': {'minecraft:potion_contents': {'potion': p}}}
RAW_FISH = {'tag': f'{NS}:raw_fish'}
SPECIES.update({
    'guardian_panther': ('cat_infusion', 'minecraft:cat', f'{NS}:guardian_panther', f'{NS}:guardian_panther_spawn_egg', 2,
                         [('bestia', 8), ('aversio', 8)], [POTION('minecraft:strong_strength'), it('minecraft:saddle')]),
    'gravekeeper': ('cat_infusion', 'minecraft:cat', f'{NS}:gravekeeper', f'{NS}:gravekeeper_spawn_egg', 6,
                    [('ordo', 16), ('mortuus', 8), ('lux', 24)],
                    [it('minecraft:bone'), it('minecraft:gold_block'), it('amber'), it('log_silverwood')]),
    'familiar': ('cat_infusion', 'minecraft:cat', f'{NS}:familiar', f'{NS}:familiar_spawn_egg', 4,
                 [('vinculum', 8), ('auram', 4), ('potentia', 16)],
                 [{'tag': 'c:balanced_shards'}, it('minecraft:black_wool'), {'tag': 'c:balanced_shards'}, it('minecraft:gold_nugget')]),
    'seawolf': ('dog_infusion', 'minecraft:wolf', f'{NS}:seawolf', f'{NS}:seawolf_spawn_egg', 2,
                [('aqua', 8), ('aer', 8), ('permutatio', 4), ('motus', 8)],
                [RAW_FISH, crystal('aqua'), RAW_FISH, POTION('minecraft:long_water_breathing')]),
    'lunar_wolf': ('dog_infusion', 'minecraft:wolf', f'{NS}:lunar_wolf', f'{NS}:lunar_wolf_spawn_egg', 4,
                   [('lux', 8), ('vacuos', 8), ('praecantatio', 16), ('permutatio', 4)],
                   [it('salis_mundus'), it('mirrored_glass'), it('salis_mundus')]),
    'nether_hound': ('dog_infusion', 'minecraft:wolf', f'{NS}:nether_hound', f'{NS}:nether_hound_spawn_egg', 6,
                     [('ignis', 24), ('aversio', 8), ('bestia', 8)],
                     [it('minecraft:lava_bucket'), it('minecraft:blaze_rod'), crystal('ignis'), it('minecraft:blaze_rod')]),
    'endersteed': ('horse_infusion', 'minecraft:horse', f'{NS}:endersteed', f'{NS}:endersteed_spawn_egg', 6,
                   [('alienis', 16), ('motus', 16), ('vacuos', 24)],
                   [it('minecraft:ender_pearl'), it('minecraft:egg'), it('minecraft:ender_pearl'), it('salis_mundus')]),
    'zombie_horse': ('horse_infusion', 'minecraft:horse', 'minecraft:zombie_horse', 'minecraft:zombie_horse_spawn_egg', 2,
                     [('mortuus', 8), ('exanimis', 8)], [it('minecraft:rotten_flesh')] * 4),
    'skeleton_horse': ('horse_infusion', 'minecraft:horse', 'minecraft:skeleton_horse', 'minecraft:skeleton_horse_spawn_egg', 2,
                       [('mortuus', 8), ('exanimis', 8)], [it('minecraft:bone')] * 4),
    # the input is the exact Endersteed type, so a plain horse does not match (the original's assignability bug)
    'nightmare': ('nightmare_infusion', f'{NS}:endersteed', f'{NS}:nightmare', f'{NS}:nightmare_spawn_egg', 8,
                  [('ignis', 32), ('motus', 16), ('vacuos', 16)],
                  [it('minecraft:nether_star'), it('minecraft:obsidian'), crystal('ignis'), it('levitator'), crystal('ignis'), it('minecraft:obsidian')]),
})
w(f'data/{NS}/tags/item/raw_fish.json', {'replace': False, 'values': [
    'minecraft:cod', 'minecraft:salmon', 'minecraft:tropical_fish', 'minecraft:pufferfish']})
for name, (research, inp, out, egg, inst, asp_pairs, comps) in SPECIES.items():
    w(f'data/{NS}/recipe/creature_infusion/{name}.json', {
        'type': f'{NS}:creature_infusion', 'species': {'input': inp, 'output': out}, 'components': comps,
        'aspects': aspects(merge(asp_pairs)), 'instability': inst, 'requires': gate(research, 1)})
    w(f'data/{NS}/recipe/infusion/display_{name}.json', {
        'type': f'{T}:infusion', 'catalyst': it(f'{NS}:vat_dummy'), 'components': comps, 'aspects': aspects(merge(asp_pairs)),
        'instability': instab(inst), 'research': gate(research, 1), 'result': {'count': 1, 'id': egg}})

# ---------------------------------------------------------------- chocolate, eggs
w(f'data/{NS}/recipe/chocolate_bar.json', {
    'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['M'], 'key': {'M': CHOC_BUCKET},
    'result': {'count': 1, 'id': f'{NS}:chocolate_bar'}})
w(f'data/{NS}/recipe/chocolate_block.json', {
    'type': 'minecraft:crafting_shapeless', 'category': 'building', 'ingredients': [it(f'{NS}:chocolate_bar')] * 9,
    'result': {'count': 1, 'id': f'{NS}:chocolate_block'}})
w(f'data/{NS}/recipe/chocolate_bar_from_block.json', {
    'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [it(f'{NS}:chocolate_block')],
    'result': {'count': 9, 'id': f'{NS}:chocolate_bar'}})
arcane_shapeless('chocolate_ice_cream', 'cow_infusion', [CHOC_BUCKET, it('minecraft:wheat')], [('aqua', 1)], 'chocolate_ice_cream')
w(f'data/{NS}/recipe/golden_egg_smelting.json', {
    'type': 'minecraft:smelting', 'category': 'misc', 'ingredient': it(f'{NS}:golden_egg'), 'result': {'id': 'minecraft:gold_nugget'},
    'experience': 1.0, 'cookingtime': 200})
# the original registered the ink egg to ore dictionary dyeBlack
w('data/c/tags/item/dyes/black.json', {'replace': False, 'values': [f'{NS}:tenebrous_egg']})

# ---------------------------------------------------------------- loot tables (entities delegate to the vanilla table of their base)
def delegate(vanilla):
    return {'type': 'minecraft:entity', 'pools': [{'rolls': 1.0, 'bonus_rolls': 0.0, 'entries': [
        {'type': 'minecraft:loot_table', 'value': f'minecraft:entities/{vanilla}'}]}]}

for ent, vanilla in [('chocolate_cow', 'cow'), ('chromatic_sheep', 'sheep'), ('self_shearing_sheep', 'sheep'),
                     ('scholar_chicken', 'chicken'), ('gold_chicken', 'chicken'), ('taintfeeder', 'pig'),
                     ('guardian_panther', 'cat'), ('gravekeeper', 'cat'), ('familiar', 'cat'), ('seawolf', 'wolf'),
                     ('lunar_wolf', 'wolf'), ('nether_hound', 'wolf'), ('endersteed', 'horse'), ('nightmare', 'horse')]:
    w(f'data/{NS}/loot_table/entities/{ent}.json', delegate(vanilla))
# the Sheeder's one string is given in code (only while it still wears its silk)
w(f'data/{NS}/loot_table/entities/sheeder.json', {'type': 'minecraft:entity', 'pools': []})
# Ore Boar: 1-3 stone (original nextInt(3) + 1 + nextInt(1 + looting)); the saddle is the vanilla pig's own drop
w(f'data/{NS}/loot_table/entities/ore_boar.json', {'type': 'minecraft:entity', 'pools': [{'rolls': 1.0, 'bonus_rolls': 0.0, 'entries': [{
    'type': 'minecraft:item', 'name': 'minecraft:stone', 'functions': [
        {'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': 1.0, 'max': 3.0}, 'add': False},
        {'function': 'minecraft:enchanted_count_increase', 'enchantment': 'minecraft:looting',
         'count': {'type': 'minecraft:uniform', 'min': 0.0, 'max': 1.0}}]}]}]})
drop_self_loot('chocolate_block')

# ---------------------------------------------------------------- scan aspects (original registerEntityTag x 2.5)
def scaled(pairs):
    return [(a, max(1, round(n * 2.5))) for a, n in pairs]

p = 'data/thaumaturge/data_maps/entity_type/entity_aspects.json'
try:
    emap = r(p)
except FileNotFoundError:
    emap = {'values': {}}
for ent, pairs in {
    'chromatic_sheep': [('bestia', 2), ('terra', 2), ('sensus', 2), ('permutatio', 2)],
    'self_shearing_sheep': [('bestia', 2), ('terra', 2), ('instrumentum', 2), ('fabrico', 2)],
    'chocolate_cow': [('bestia', 3), ('terra', 3), ('sensus', 3)],
    'scholar_chicken': [('bestia', 2), ('volatus', 2), ('aer', 1), ('tenebrae', 2), ('cognitio', 2)],
    'gold_chicken': [('bestia', 2), ('volatus', 2), ('aer', 1), ('desiderium', 3)],
    'ore_boar': [('bestia', 2), ('terra', 2), ('metallum', 4)],
    'taintfeeder': [('bestia', 2), ('terra', 2), ('victus', 2), ('ordo', 2)],
    'sheeder': [('bestia', 3), ('fabrico', 4)],
    'guardian_panther': [('bestia', 4), ('aversio', 4), ('perditio', 4)],
    'familiar': [('bestia', 3), ('praecantatio', 3), ('auram', 3)],
    'gravekeeper': [('bestia', 3), ('mortuus', 3), ('ordo', 3)],
    'seawolf': [('bestia', 3), ('terra', 3), ('aqua', 3)],
    'lunar_wolf': [('bestia', 3), ('terra', 3), ('praecantatio', 3)],
    'nether_hound': [('bestia', 3), ('terra', 3), ('ignis', 3)],
    'endersteed': [('bestia', 3), ('alienis', 4)],
    'nightmare': [('bestia', 3), ('alienis', 4), ('ignis', 4), ('motus', 4)],
}.items():
    emap['values'][f'{NS}:{ent}'] = aspects(scaled(pairs))
w(p, emap)

# ---------------------------------------------------------------- research (original cells; all concealed, parent general_infusion)
GI = f'{NS}:general_infusion'
D = lambda names: [f'{NS}:infusion/display_{n}' for n in names]
entry('cow_infusion', 9, -5, f'{NS}:species_cow', [GI], [('bestia', 5), ('aqua', 5), ('permutatio', 5)],
      D(['chocolate_cow', 'mooshroom']) + [f'{NS}:arcane_workbench/chocolate_ice_cream'], meta=['hidden'], complexity=1)
entry('sheep_infusion', 10, -5, f'{NS}:species_sheep', [GI], [('bestia', 3), ('fabrico', 3), ('sensus', 3)],
      D(['chromatic_sheep', 'self_shearing_sheep']), meta=['hidden'], complexity=1)
entry('chicken_infusion', 11, -5, f'{NS}:species_chicken', [GI],
      [('bestia', 5), ('aqua', 5), ('desiderium', 3), ('tenebrae', 3)], D(['scholar_chicken', 'gold_chicken']), meta=['hidden'], complexity=1)
entry('pig_infusion', 12, -5, f'{NS}:species_pig', [GI],
      [('bestia', 5), ('desiderium', 5), ('metallum', 3), ('vitium', 3), ('victus', 3)], D(['ore_boar', 'taintfeeder']),
      meta=['hidden'], complexity=1)
entry('sheeder_infusion', 10, -7, f'{NS}:species_sheep', [f'{NS}:sheep_infusion'], [('fabrico', 4), ('bestia', 3), ('permutatio', 3)],
      D(['sheeder_from_sheep', 'sheeder_from_spider']), meta=['hidden'], complexity=2)

# ---- H3-2 research (original cells; all concealed). cat/dog have three stages (the original's three texts), horse and nightmare two
entry('cat_infusion', 13, -5, f'{NS}:species_cat', [GI], [('bestia', 5), ('praecantatio', 3), ('exanimis', 3)],
      D(['guardian_panther', 'familiar', 'gravekeeper']), meta=['hidden'], complexity=1, stages=3)
entry('dog_infusion', 14, -5, f'{NS}:species_wolf', [GI], [('bestia', 5), ('lux', 3), ('ignis', 3), ('aqua', 3), ('praecantatio', 3)],
      D(['seawolf', 'lunar_wolf', 'nether_hound']), meta=['hidden'], complexity=1, stages=3)
entry('horse_infusion', 15, -5, f'{NS}:species_horse', [GI], [('bestia', 4), ('motus', 5), ('alienis', 4)],
      D(['endersteed', 'zombie_horse', 'skeleton_horse']), meta=['hidden'], complexity=2)
# TC4 LEVITATOR -> Thaumaturge's own levitator entry
entry('nightmare_infusion', 17, -7, f'{NS}:species_horse', [f'{NS}:horse_infusion', f'{T}:levitator'],
      [('ignis', 4), ('vacuos', 3), ('motus', 3)], D(['nightmare']), meta=['hidden'], complexity=2)

# ---------------------------------------------------------------- models, blockstate and the original art (LGPL)
for item in ['chocolate_bucket', 'chocolate_bar', 'chocolate_ice_cream', 'tenebrous_egg', 'golden_egg',
             'species_cow', 'species_sheep', 'species_chicken', 'species_pig', 'species_spider',
             'species_cat', 'species_wolf', 'species_horse']:
    gen(item)
for ent in ['chocolate_cow', 'chromatic_sheep', 'self_shearing_sheep', 'sheeder', 'scholar_chicken', 'gold_chicken', 'ore_boar', 'taintfeeder',
            'guardian_panther', 'gravekeeper', 'familiar', 'seawolf', 'lunar_wolf', 'nether_hound', 'endersteed', 'nightmare']:
    spawn_egg_model(ent)
w(f'assets/{NS}/models/block/chocolate_block.json', {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'{NS}:block/chocolate_block'}})
block_state_simple('chocolate_block')
w(f'assets/{NS}/models/item/chocolate_block.json', {'parent': f'{NS}:block/chocolate_block'})

copy_from_jar({
    'textures/entity/chocolatecow.png': 'entity/chocolate_cow.png',
    'textures/entity/scholarchicken.png': 'entity/scholar_chicken.png',
    'textures/entity/goldchicken.png': 'entity/gold_chicken.png',
    'textures/entity/oreboar.png': 'entity/ore_boar.png',
    'textures/entity/taintfeeder.png': 'entity/taintfeeder.png',
    'textures/entity/taintfeeder_eyes.png': 'entity/taintfeeder_eyes.png',
    'textures/entity/sheeder.png': 'entity/sheeder.png',
    'textures/entity/sheederoverlay.png': 'entity/sheeder_overlay.png',
    'textures/items/icecream.png': 'item/chocolate_ice_cream.png',
    'textures/items/tenebrousegg.png': 'item/tenebrous_egg.png',
    'textures/items/goldegg.png': 'item/golden_egg.png',
    'textures/items/cow.png': 'item/species_cow.png',
    'textures/items/sheep.png': 'item/species_sheep.png',
    'textures/items/chicken.png': 'item/species_chicken.png',
    'textures/items/pig.png': 'item/species_pig.png',
    'textures/items/spider.png': 'item/species_spider.png',
    'textures/blocks/chocolate.png': 'block/chocolate_block.png',
    # H3-2 (the horse skins are not copied: their layout is for the 1.7.10 horse model, see SpeciesClientH3)
    'textures/entity/gravekeeper.png': 'entity/gravekeeper.png',
    'textures/entity/familiar.png': 'entity/familiar.png',
    'textures/entity/seawolf.png': 'entity/seawolf.png',
    'textures/entity/lunarwolf.png': 'entity/lunarwolf.png',
    'textures/entity/netherhound.png': 'entity/netherhound.png',
    'textures/items/cat.png': 'item/species_cat.png',
    'textures/items/wolf.png': 'item/species_wolf.png',
    'textures/items/horse.png': 'item/species_horse.png',
})

# the Taintfeeder's glow: our own soft round glow (white, tinted 0xAAB1FF by the renderer), in place of Thaumcraft's node sprite
def glow_px(size=32):
    px = []
    c = (size - 1) / 2.0
    for y in range(size):
        for x in range(size):
            d = ((x - c) ** 2 + (y - c) ** 2) ** 0.5 / c
            a = 0 if d >= 1.0 else int(255 * (1.0 - d) ** 1.4)
            px.append((a, a, a, a))  # premultiplied: the eyes render type adds RGB and ignores alpha
    return px

write_png(os.path.join(A, 'textures/entity/taintfeeder_glow.png'), 32, 32, glow_px())

# the Lunar Wolf's moon glow: a soft halo with a brighter core and a thin ring (white; the renderer tints it 0xAAB1FF)
def moon_px(size=32):
    px = []
    c = (size - 1) / 2.0
    for y in range(size):
        for x in range(size):
            d = ((x - c) ** 2 + (y - c) ** 2) ** 0.5 / c
            halo = 0.0 if d >= 1.0 else (1.0 - d) ** 2.2
            core = 0.0 if d >= 0.35 else (1.0 - d / 0.35) ** 1.5
            ring = max(0.0, 1.0 - abs(d - 0.62) / 0.07) * 0.55
            a = int(255 * min(1.0, halo * 0.6 + core + ring))
            px.append((a, a, a, a))  # premultiplied, as above
    return px

write_png(os.path.join(A, 'textures/entity/lunar_glow.png'), 32, 32, moon_px())

# Glow masks for the two horses, on the 1.21 horse UV (64 x 64; vanilla HorseModel boxes: mane texOffs 56,36 2x16x2, tail 42,36
# 3x14x4, legs 48,21 4x11x4, eye pixels of the head's side faces at 3,21 and 16,21). Our own art in the art kit's ramps; black =
# no glow (the eyes render type adds RGB). They stand in for what the original 128 x 128 skins paint on a black horse: the
# Nightmare's burning mane, tail and hooves and red eyes, the Endersteed's purple eyes.
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', '..', 'tools', 'art-style'))
from artkit import tone as kit_tone

def _flick(x, y, s):
    return ((x * 73856093) ^ (y * 19349663) ^ (s * 83492791)) % 97 / 97.0

def horse_glow(kind):
    px = [(0, 0, 0, 0)] * (64 * 64)
    def put(x, y, material, i):
        px[y * 64 + x] = kit_tone(material, i)[:3] + (255,)
    if kind == 'endersteed':
        for x in (3, 16):
            put(x, 21, 'rift_glass', 4)
        return px
    for x in (3, 16):
        put(x, 21, 'blood', 4)
    for y in range(36, 54):          # mane: bright at the crest, flecked, darker toward the withers
        for x in range(56, 64):
            t = 5 if y < 40 else (4 if y < 47 else 3)
            put(x, y, 'ember', t - (1 if _flick(x, y, 3) < 0.3 else 0))
    for y in range(36, 54):          # tail: hot at the dock, cooling to a dark tip
        for x in range(42, 56):
            t = 5 if y < 42 else (4 if y < 46 else (3 if y < 50 else 2))
            put(x, y, 'ember', t - (1 if _flick(x, y, 7) < 0.3 else 0))
    for x in range(48, 64):          # hooves: the bottom row of every leg face, and the sole
        put(x, 35, 'ember', 4)
        if _flick(x, 34, 5) < 0.5:
            put(x, 34, 'ember', 2)
    for y in range(21, 25):
        for x in range(56, 60):
            put(x, y, 'ember', 3)
    return px

write_png(os.path.join(A, 'textures/entity/nightmare_glow.png'), 64, 64, horse_glow('nightmare'))
write_png(os.path.join(A, 'textures/entity/endersteed_glow.png'), 64, 64, horse_glow('endersteed'))
_stale = os.path.join(A, 'textures/entity/aura_white.png')   # the old whole-body glow sheet
if os.path.exists(_stale):
    os.remove(_stale)
print('H3-1 species data done')

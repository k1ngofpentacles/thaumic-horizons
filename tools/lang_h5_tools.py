"""H5 cycle 1 (lane C) lang: the Injector, Blast Phials, Alchemite, the light orbs and the three tool foci. Read-modify-write of
en_us.json, so it runs after gen_lang.py (via gen_all.py). Original text through o(); port-only strings are literals.
Run from the module root."""
import json
NS = 'thaumichorizons'
PATH = f'src/main/resources/assets/{NS}/lang/en_us.json'
old = {}
for line in open('tools/original/en_US.lang', encoding='utf-8'):
    line = line.rstrip('\r\n')
    if '=' in line and not line.startswith('#'):
        k, v = line.split('=', 1); old[k.strip()] = v
def o(k): return old[k]
L = json.load(open(PATH, encoding='utf-8'))

# research: stage_0 is the original page, stage_1 says how the port plays
ENTRIES = {
    'blast_phial': ('blastPhial', 'Four glass phials, a pinch of gunpowder and one blood syringe make four unfilled blast phials. The Seroconverter fills one just as it would a syringe, and it comes out a Blast Phial carrying whatever effects you chose. Thrown, it bursts over everything within four blocks like a splash potion, its effects weaker the farther they land from the burst.'),
    'injector': ('injector', 'Using the injector while sneaking opens its drum, which takes seven injections or blast phials, one to a chamber. It is drawn like a bow, and a short pull gives a weak shot where a full pull gives a critical hit. If the first chamber is empty, the next use turns the drum. Power, Punch, Flame and Unbreaking all work on it, and Infinity is accepted but does nothing. Dispensers fire syringes and phials too.'),
    'alchemite': ('alchemite', 'Alchemite is lit as TNT is, by flint and steel, redstone, fire or a burning arrow, and its blast reaches five blocks without setting anything alight. Every block in the blast that holds aspects gives up its crystals in place of its drops, one crystal for each point of each aspect. Blocks without aspects drop as they always would. Creatures it kills drop crystals through Liquid Death, and a node caught in it is destroyed, starts fading or turns unstable.'),
    'focus_illumination': ('focusIllumination', 'Illumination is a spell part, cast at a block with Touch. In the Focal Manipulator you can tint its orbs any of the sixteen dye colors. The Solar light, the other choice there, burns the undead. Each orb costs one Aer and one Ignis vis, drawn from a wand you keep ready at hand. It lasts until you strike it.'),
    'focus_liquefaction': ('focusLiquefaction', 'Liquefaction is a spell part, cast along a Beam. Stone slowly melts into lava, ice into water and grass into dirt, while plants and leaves burn away, TNT is lit and anything a furnace could smelt is smelted where it stands. Creatures caught in the beam are burned, and loose items on the ground are smelted at once.<BR>Each block costs two fifths of a vis of Ignis, drawn from a wand you keep ready at hand. Potency speeds the work and Purity sends ores through their native clusters. The Nuggets setting yields the extra nuggets an infernal furnace would give, and Enlarge widens the beam to a 3x3x3 block.'),
    'focus_disintegration': ('focusDisintegration', 'Disintegration is a spell part, cast along a Beam. Blocks that hold aspects, and loose items, are unmade into crystals. Creatures take dissolve damage and drop crystals when they die, though the beam never harms you or any other thaumaturge. Each block costs three tenths of a vis each of Ignis, Perditio and Terra, drawn from the wands you keep ready at hand. Potency raises its speed and damage, Enervation adds damage and Slowness, and Enlarge widens it to a 3x3x3 block.'),
}
for rid, (orig, note) in ENTRIES.items():
    L[f'research.{NS}.{rid}.title'] = o(f'tc.research_name.{orig}')
    L[f'research.{NS}.{rid}.stage_0'] = o(f'{orig}1')
    L[f'research.{NS}.{rid}.stage_1'] = note

# items, blocks, entities
L[f'item.{NS}.blast_phial_blood'] = o('item.syringeBlood.1.name')
L[f'item.{NS}.blast_phial'] = o('item.injection.1.name')
L[f'item.{NS}.injector'] = o('item.injector.name')
L[f'block.{NS}.alchemite'] = o('tile.ThaumicHorizons_alchemite.name')
L[f'block.{NS}.light_orb'] = o('tile.ThaumicHorizons_light.name')
L[f'block.{NS}.light_orb_solar'] = 'Solar Light Orb'
L[f'entity.{NS}.primed_alchemite'] = o('entity.ThaumicHorizons.PrimedAlchemite.name')
L[f'entity.{NS}.syringe'] = o('entity.ThaumicHorizons.Syringe.name')
L[f'entity.{NS}.blast_phial'] = o('entity.ThaumicHorizons.BlastPhial.name')
L[f'{NS}.tools.novis'] = 'Your wands do not hold enough vis.'

# spell parts
L[f'spell.{NS}.liquefaction.name'] = 'Liquefaction'
L[f'spell.{NS}.liquefaction.desc'] = ('A fiery beam that works on matter: melts stone to lava, ice to water, grass to dirt, burns away plants, smelts anything a furnace would '
                                      'and burns creatures. 0.40 Ignis vis per block from a wand in your hotbar. ' + o('focus.upgrade.nuggets.text') + ' ' + o('focus.upgrade.purity.text'))
L[f'spell.{NS}.disintegration.name'] = 'Disintegration'
L[f'spell.{NS}.disintegration.desc'] = ('A beam that unmakes blocks and loose items into crystallised essentia, and dissolves creatures (players are immune). '
                                        '0.30 each of Ignis, Perditio and Terra vis per block from wands in your hotbar. ' + o('focus.upgrade.enervation.text'))
L[f'spell.{NS}.illumination.name'] = 'Illumination'
L[f'spell.{NS}.illumination.desc'] = ('Leaves a permanent orb of light in the empty cell beside the block you touch: 1 Aer and 1 Ignis vis from a wand in your hotbar. '
                                      'Strike an orb to remove it. ' + o('focus.upgrade.solar.text'))
L[f'spell.{NS}.setting.nuggets'] = o('focus.upgrade.nuggets.name')
L[f'spell.{NS}.setting.purity'] = o('focus.upgrade.purity.name')
L[f'spell.{NS}.setting.enervation'] = o('focus.upgrade.enervation.name')
L[f'spell.{NS}.setting.solar'] = o('focus.upgrade.solar.name')
L[f'spell.{NS}.setting.enlarge'] = 'Enlarge'
L[f'spell.{NS}.setting.colour'] = 'Colour'
for v, name in (('off', 'Off'), ('on', 'On'), ('i', 'I'), ('ii', 'II'), ('iii', 'III')):
    for part, key in (('liquefaction', 'nuggets'), ('liquefaction', 'purity'), ('liquefaction', 'enlarge'), ('disintegration', 'enervation'),
                      ('disintegration', 'enlarge'), ('illumination', 'solar')):
        L[f'spell.{NS}.value.{part}.{key}.{v}'] = name
DYE_NAMES = ['Black', 'Red', 'Green', 'Brown', 'Blue', 'Purple', 'Cyan', 'Silver', 'Gray', 'Pink', 'Lime', 'Yellow', 'Light Blue', 'Magenta',
             'Orange', 'White']
for key, name in zip(['black', 'red', 'green', 'brown', 'blue', 'purple', 'cyan', 'silver', 'gray', 'pink', 'lime', 'yellow', 'light_blue',
                      'magenta', 'orange', 'white'], DYE_NAMES):
    L[f'spell.{NS}.value.illumination.colour.{key}'] = name

with open(PATH, 'w', encoding='utf-8') as f:
    json.dump(L, f, indent=2, ensure_ascii=False); f.write('\n')
print('horizons tools lang done')

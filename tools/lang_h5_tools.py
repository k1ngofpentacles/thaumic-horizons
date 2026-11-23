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
    'blast_phial': ('blastPhial', 'Four glass phials, a pinch of gunpowder and one blood syringe make four unfilled blast phials. Put one in the Seroconverter like a syringe and it comes out as a Blast Phial carrying the effects you chose. Throw it with right-click; it splashes everything within four blocks like a splash potion, the effect fading with distance.'),
    'injector': ('injector', 'Open the drum with sneak and right-click; it takes seven injections or blast phials, one per chamber. Draw it like a bow: a short pull gives a weak shot, a full pull a critical hit. An empty first chamber turns the drum on the next click. Power, Punch, Flame and Unbreaking work; Infinity is accepted and does nothing. Dispensers fire syringes and phials too.'),
    'alchemite': ('alchemite', 'Alchemite lights like TNT (flint and steel, redstone, fire, burning arrows) and blows up for five blocks with no fire. Every block in the blast that has aspects gives its crystals (one stack per aspect, one crystal per point) in place of its drops; blocks without aspects drop as normal. Creatures it kills drop crystals through Liquid Death. A node caught in it is destroyed, starts fading or turns unstable.'),
    'focus_illumination': ('focusIllumination', 'This is a spell part: Illumination, aimed at a block with Touch. The Focal Manipulator offers sixteen dye colours (the orb\'s colour) and a Solar setting that burns undead. Each orb costs one Aer and one Ignis vis from a wand in your hotbar, and lasts until you strike it.'),
    'focus_liquefaction': ('focusLiquefaction', 'This is a spell part: Liquefaction, on a Beam. Stone melts into lava slowly, ice into water, grass into dirt, plants and leaves burn away, TNT is lit and furnace-smeltable blocks are smelted in place; creatures are burned and loose items on the ground are smelted at once. Each block costs 0.40 Ignis vis from a wand in your hotbar. Settings: Potency (speed), Nuggets (infernal furnace bonus nuggets), Purity (ores through their native clusters) and Enlarge (3x3x3).'),
    'focus_disintegration': ('focusDisintegration', 'This is a spell part: Disintegration, on a Beam. Blocks that have aspects, and loose items, are unmade into crystals; creatures take dissolve damage and drop crystals when they die; players are immune. Each block costs 0.30 each of Ignis, Perditio and Terra vis from wands in your hotbar. Settings: Potency (speed and damage), Enervation (more damage and Slowness) and Enlarge (3x3x3).'),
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

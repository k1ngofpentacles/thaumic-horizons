"""H1 cycle 5 (lane A): the critter jar (soul_jar) and the Containment focus. Writes the spell part, the uncontainable tag, the research
entry focus_containment, the focus infusion recipe, the jar's block/item models, blockstate, loot table and original art (the original's
jar_*.png are TC4-derived, so the glass, lid, particle frames and focus icon are drawn here), and the jar's scan aspects.
Run from the module root (via gen_all.py, after gen_h1_blood.py). Lang: lang_h1_jar.py."""
import math, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

# ---------------------------------------------------------------- spell part
def setting(key, lo, hi, default, complexity, vis=None, labels=None):
    s = {'key': key, 'min': lo, 'max': hi, 'name': f'spell.{NS}.setting.{key}', 'default': default, 'complexity': complexity}
    if vis is not None:
        s['vis'] = vis
    if labels:
        s['labels'] = [f'spell.{NS}.value.containment.{key}.{v}' for v in labels]
    return s

# Original cost: aer 10 + perditio 10 every tick = 0.2 vis per tick = 4 vis per second. Thaumaturge pays (complexity x 0.2 + vis) per
# second of channel: Beam (6) + Containment (6) = 2.4, so the part adds 1.6 to land on the original's 4.0.
w(f'data/{NS}/thaumaturge/spell_part/containment.json', {
    'aspect': f'{T}:vinculum', 'behavior': {'type': f'{NS}:containment'}, 'color': 0x4466FF, 'complexity': 6, 'vis': 1.6,
    'icon': f'{NS}:textures/foci/containment.png',
    'research': {'entry': f'{NS}:focus_containment'},
    'settings': [setting('potency', 0, 3, 0, 3.0, vis=1.0),
                 setting('slow', 0, 2, 0, 2.0, labels=['off', 'i', 'ii'])]})
# creatures the beam can never take (golems are refused in code by class; players by code)
w(f'data/{NS}/tags/entity_type/uncontainable.json', {'replace': False, 'values': [
    'minecraft:ender_dragon', 'minecraft:wither', {'id': 'minecraft:warden', 'required': False}]})

# ---------------------------------------------------------------- research and the focus recipe
# Original (8, -3), concealed, parents DISTILESSENTIA and FOCUSPORTABLEHOLE (hidden): the beam focus and basic alchemy.
entry('focus_containment', 8, -3, f'focus:{NS}:containment', [f'{T}:focus_beam', f'~{T}:base_alchemy'],
      [('vinculum', 6), ('vacuos', 6), ('motus', 2)], [f'{NS}:infusion/focus_containment'], meta=['hidden'], complexity=3)
# Preset: channelled Beam (the original reached 10 blocks; Thaumaturge's range goes 8, 12, ... so 12) -> Containment.
preset = {'style': 'channeled', 'root': {'part': f'{T}:origin', 'children': [
    {'part': f'{T}:beam', 'settings': {'range': 12}, 'children': [{'part': f'{NS}:containment'}]}]}}
# Original infusion: Portable Hole focus + 4 amber, 2 cobweb, 2 iron bars; vacuos 32, vinculum 32, iter 8 (motus); instability 6.
infusion('focus_containment', 'focus_containment', [('vacuos', 32), ('vinculum', 32), ('motus', 8)], it('focus_1'),
         [it('amber'), it('minecraft:cobweb'), it('amber'), it('minecraft:iron_bars'), it('amber'), it('minecraft:cobweb'), it('amber'),
          it('minecraft:iron_bars')], 6, None, result_obj=focus_result('focus_containment', preset))

# ---------------------------------------------------------------- jar: block, item, loot
JAR_BODY = {'from': [3, 0, 3], 'to': [13, 12, 13], 'faces': {d: {'texture': '#glass'} for d in ('north', 'south', 'east', 'west', 'up', 'down')}}
JAR_LID = {'from': [5, 12, 5], 'to': [11, 14, 11], 'faces': {d: {'texture': '#lid'} for d in ('north', 'south', 'east', 'west', 'up', 'down')}}
w(f'assets/{NS}/models/block/soul_jar.json', {
    'parent': 'minecraft:block/block', 'render_type': 'minecraft:translucent',
    'textures': {'glass': f'{NS}:block/soul_jar_glass', 'lid': f'{NS}:block/soul_jar_lid', 'particle': f'{NS}:block/soul_jar_glass'},
    'elements': [JAR_BODY, JAR_LID]})
block_state_simple('soul_jar')
w(f'assets/{NS}/models/item/soul_jar.json', {'parent': f'{NS}:block/soul_jar'})
# The filled jar drops itself carrying the creature (component copied from the block entity); wand release removes the block with no drop.
w(f'data/{NS}/loot_table/blocks/soul_jar.json', {
    'type': 'minecraft:block', 'random_sequence': f'{NS}:blocks/soul_jar',
    'pools': [{'rolls': 1.0, 'bonus_rolls': 0.0, 'conditions': [{'condition': 'minecraft:survives_explosion'}],
               'entries': [{'type': 'minecraft:item', 'name': f'{NS}:soul_jar', 'functions': [
                   {'function': 'minecraft:copy_components', 'source': 'block_entity', 'include': [f'{NS}:critter']}]}]}]})
add_item_aspects('soul_jar', [('vitreus', 2), ('vinculum', 2)])

# ---------------------------------------------------------------- art (all drawn here)
def noise(x, y, s):
    return ((x * 73856093) ^ (y * 19349663) ^ (s * 83492791)) % 97 / 97.0

def glass():
    px = []
    for y in range(16):
        for x in range(16):
            edge = x in (0, 15) or y in (0, 15)
            a = 150 if edge else 64
            c = (200, 235, 245) if edge else (165, 205, 225)
            if not edge and x in (3, 4) and 2 <= y <= 12:
                c, a = (245, 252, 255), 120       # a highlight down the left
            if not edge and x == 12 and 3 <= y <= 11:
                c, a = (110, 150, 175), 90        # a shade down the right
            px.append((c[0], c[1], c[2], a))
    return px

def lid():
    px = []
    for y in range(16):
        for x in range(16):
            n = noise(x, y, 5)
            base = (126, 88, 56) if (x + y) % 5 else (112, 76, 48)
            k = 0.88 + 0.24 * n
            px.append((int(base[0] * k), int(base[1] * k), int(base[2] * k), 255))
    return px

write_png(os.path.join(A, 'textures/block/soul_jar_glass.png'), 16, 16, glass())
write_png(os.path.join(A, 'textures/block/soul_jar_lid.png'), 16, 16, lid())

# the jarring flash: 16 frames of a three-armed swirl (frame f turns by f/16 of an arm gap, so the loop is seamless)
SIZE = 32
frames = []
for f in range(16):
    px = []
    phase = 2 * math.pi * f / 16
    for y in range(SIZE):
        for x in range(SIZE):
            dx, dy = x + 0.5 - SIZE / 2, y + 0.5 - SIZE / 2
            r = math.hypot(dx, dy) / (SIZE / 2)
            th = math.atan2(dy, dx)
            arm = 0.5 + 0.5 * math.cos(3 * th - 5.0 * r + phase)
            a = max(0.0, 1.0 - r) ** 1.2 * (0.25 + 0.75 * arm)
            core = max(0.0, 1.0 - r * 3.0)
            px.append((int(110 + 140 * core), int(150 + 100 * core), 255, int(255 * min(1.0, a + core * 0.5)) if r < 1 else 0))
    write_png(os.path.join(A, f'textures/particle/containment_{f}.png'), SIZE, SIZE, px)
w(f'assets/{NS}/particles/containment.json', {'textures': [f'{NS}:containment_{f}' for f in range(16)]})

def focus_icon():
    """32 x 32 white: a jar outline with a lid and a small creature inside."""
    SS = 4
    def inside(x, y):
        body = 9 <= x <= 23 and 11 <= y <= 28
        hollow = 11 <= x <= 21 and 13 <= y <= 26
        lid_ = 12 <= x <= 20 and 6 <= y <= 10.5
        neck = 11 <= x <= 21 and 10.5 <= y <= 12
        dot = (x - 16) ** 2 + (y - 21) ** 2 <= 3.6 ** 2
        return lid_ or neck or (body and not hollow) or dot
    px = []
    for y in range(32):
        for x in range(32):
            hits = sum(1 for j in range(SS) for i in range(SS) if inside(x + (i + 0.5) / SS, y + (j + 0.5) / SS))
            a = hits * 255 // (SS * SS)
            px.append((255, 255, 255, a) if a else (0, 0, 0, 0))
    return px
write_png(os.path.join(A, 'textures/foci/containment.png'), 32, 32, focus_icon())
print('H1 jar data done')

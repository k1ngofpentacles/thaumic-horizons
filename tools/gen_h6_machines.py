"""H6-1: the Balanced Shard (item, shapeless recipe, tag c:balanced_shards, aspects) and the four H6 vis machines (Vis Dynamo, Essentia
Dynamo, Node Monitor, Ethereal Shard): research entries at the original cells, infusion recipes (TC4 amounts kept, instability /2.5),
models, blockstates, loot, own art (nothing Thaumcraft-derived: the original TH-own GUI is the only copied file). Run from the module
root via gen_all.py (after gen_h5_tools.py). Lang: lang_h6_machines.py.

TC4 -> Thaumaturge: AURA auram, ENERGY potentia, EXCHANGE permutatio, MECHANISM machina, WATER aqua, SENSES sensus, VOID vacuos;
Piston stays a piston; Primal Charm, Thaumium ingot, Alchemical Construct, Alchemical Centrifuge, Greatwood planks, Zombie Brain, Thaumometer
by their Thaumaturge ids; Air Shard -> an aer essentia crystal; Nitor -> the nitors tag; Balanced Shard -> ours."""
import math, os, random, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

SHARD = {'tag': 'c:balanced_shards'}

# ---------------------------------------------------------------- the Balanced Shard
w('data/c/tags/item/balanced_shards.json', {'replace': False, 'values': [f'{NS}:balanced_shard']})
w(f'data/{NS}/recipe/balanced_shard.json', {
    'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [crystal(p) for p in PRIMALS],
    'result': {'count': 1, 'id': f'{NS}:balanced_shard'}})
add_item_aspects('balanced_shard', [(p, 1) for p in PRIMALS] + [('vitreus', 2)])

# ---------------------------------------------------------------- research (original cells; concealed -> hidden)
VP = f'~{T}:vis_relay'
entry('vis_dynamo', 3, 2, f'{NS}:vis_dynamo', [f'{T}:infusion', VP], [('auram', 5), ('machina', 5), ('potentia', 5)],
      [f'{NS}:infusion/vis_dynamo'], complexity=2)
entry('essentia_dynamo', 3, 4, f'{NS}:essentia_dynamo', [f'{NS}:vis_dynamo', f'~{T}:infusion', VP],
      [('auram', 5), ('machina', 5), ('potentia', 5), ('aqua', 5)], [f'{NS}:infusion/essentia_dynamo'], meta=['hidden'], complexity=2)
entry('node_monitor', 1, 6, f'{NS}:node_monitor', [f'{T}:infusion'], [('auram', 3), ('machina', 3), ('sensus', 3)],
      [f'{NS}:infusion/node_monitor'], complexity=1)
entry('ethereal_shard', 1, 4, f'{NS}:ethereal_shard', [f'{NS}:shard_trans', f'~{T}:infusion', VP],
      [('auram', 8), ('potentia', 16), ('vacuos', 16), ('praecantatio', 8)], [f'{NS}:infusion/ethereal_shard'], meta=['hidden'], complexity=3)

# ---------------------------------------------------------------- infusion recipes
infusion('vis_dynamo', 'vis_dynamo', [('auram', 4), ('potentia', 16), ('permutatio', 16), ('machina', 16)], it('minecraft:piston'),
         [it('primal_charm'), it('minecraft:gold_ingot'), it('plank_greatwood'), it('minecraft:gold_ingot')], 5, 'vis_dynamo')
infusion('essentia_dynamo', 'essentia_dynamo', [('auram', 4), ('potentia', 16), ('permutatio', 16), ('machina', 16), ('aqua', 32)],
         it('minecraft:piston'),
         [it('ingot_thaumium'), it('alchemical_construct'), it('plank_greatwood'), it('ingot_thaumium'), it('centrifuge')], 5, 'essentia_dynamo')
infusion('node_monitor', 'node_monitor', [('auram', 2), ('sensus', 8), ('machina', 8)], it('thaumometer'),
         [it('brain'), it('minecraft:comparator'), crystal('aer')], 2, 'node_monitor')
infusion('ethereal_shard', 'ethereal_shard', [('auram', 8), ('potentia', 32), ('vacuos', 32)], SHARD,
         [{'tag': f'{T}:nitors'}] * 4, 7, 'ethereal_shard')
add_item_aspects('vis_dynamo', [('auram', 4), ('machina', 4), ('potentia', 4)])
add_item_aspects('essentia_dynamo', [('auram', 4), ('machina', 4), ('potentia', 4), ('aqua', 4)])
add_item_aspects('node_monitor', [('auram', 2), ('sensus', 4), ('machina', 4)])
add_item_aspects('ethereal_shard', [('auram', 4), ('potentia', 4), ('vacuos', 4), ('praecantatio', 2)])

# ---------------------------------------------------------------- models, blockstates, loot
for name in ('balanced_shard', 'vis_dynamo', 'essentia_dynamo', 'node_monitor', 'ethereal_shard'):
    gen(name)
for name in ('vis_dynamo', 'essentia_dynamo', 'ethereal_shard'):
    w(f'assets/{NS}/models/block/{name}.json', {'textures': {'particle': f'{NS}:block/{name}'}})
    block_state_simple(name)
    drop_self_loot(name)
w(f'assets/{NS}/models/block/node_monitor.json', {'textures': {'particle': f'{NS}:block/node_monitor'}})
w(f'assets/{NS}/blockstates/node_monitor.json', {'variants': {
    f'facing={f},powered={p}': {'model': f'{NS}:block/node_monitor'}
    for f in ('down', 'east', 'north', 'south', 'up', 'west') for p in ('false', 'true')}})
drop_self_loot('node_monitor')

# ---------------------------------------------------------------- art (all drawn here)
def canvas(wid, hei):
    return [(0, 0, 0, 0)] * (wid * hei)

def put(px, wid, x, y, c):
    if 0 <= x < wid and 0 <= y < len(px) // wid:
        px[y * wid + x] = c

def shade(c, f):
    return (max(0, min(255, int(c[0] * f))), max(0, min(255, int(c[1] * f))), max(0, min(255, int(c[2] * f))), 255)

def save(path, wid, hei, px):
    write_png(os.path.join(A, 'textures', path), wid, hei, px)

PRIMAL_RGB = {'aer': (255, 255, 126), 'terra': (86, 195, 67), 'ignis': (255, 90, 1), 'aqua': (60, 212, 252), 'ordo': (213, 212, 236),
              'perditio': (64, 64, 64)}

def shard_icon():
    px = canvas(16, 16)
    order = ['aer', 'terra', 'ignis', 'aqua', 'ordo', 'perditio']
    for y in range(16):
        for x in range(16):
            dx, dy = (x - 7.5) / 5.0, (y - 7.5) / 7.5
            if abs(dx) + abs(dy) <= 1.0:
                ang = (math.atan2(dy, dx) + math.pi) / (2 * math.pi)
                c = PRIMAL_RGB[order[min(5, int(ang * 6))]]
                lit = 1.15 - 0.45 * (abs(dx) + abs(dy)) + (0.15 if dx < 0 and dy < 0 else 0)
                px[y * 16 + x] = shade(c, lit)
    return px

def rect(px, wid, x0, y0, x1, y1, c):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            put(px, wid, x, y, c)

def ring(px, wid, cx, cy, r, c):
    for a in range(0, 360, 6):
        put(px, wid, int(round(cx + math.cos(math.radians(a)) * r)), int(round(cy + math.sin(math.radians(a)) * r * 0.55)), c)

def dynamo_icon(metal, dark):
    px = canvas(16, 16)
    rect(px, 16, 1, 11, 14, 14, dark)
    rect(px, 16, 1, 11, 14, 11, shade(dark, 1.3))
    rect(px, 16, 6, 8, 9, 10, shade(dark, 1.1))
    ring(px, 16, 7.5, 5, 5.5, metal)
    ring(px, 16, 7.5, 5, 3.5, shade(metal, 0.8))
    return px

def monitor_icon():
    px = canvas(16, 16)
    rect(px, 16, 1, 4, 14, 12, (70, 74, 84, 255))
    rect(px, 16, 1, 4, 14, 4, (110, 116, 130, 255))
    rect(px, 16, 3, 6, 12, 10, (20, 40, 40, 255))
    for x in range(4, 12):
        put(px, 16, x, 8, (80, 230, 200, 255))
    return px

def ethereal_icon():
    px = canvas(16, 16)
    for y in range(16):
        for x in range(16):
            dx, dy = (x - 7.5) / 3.2, (y - 7.5) / 7.5
            if abs(dx) + abs(dy) <= 1.0:
                px[y * 16 + x] = shade((170, 110, 255), 1.2 - 0.5 * (abs(dx) + abs(dy)))
    for x, y in ((3, 5), (12, 4), (12, 11), (3, 11)):
        put(px, 16, x, y, (230, 200, 255, 255))
    return px

for name, px in (('balanced_shard', shard_icon()), ('vis_dynamo', dynamo_icon((235, 190, 60, 255), (120, 84, 40, 255))),
                 ('essentia_dynamo', dynamo_icon((150, 120, 200, 255), (60, 58, 80, 255))), ('node_monitor', monitor_icon()),
                 ('ethereal_shard', ethereal_icon())):
    if name != 'node_monitor':   # the node monitor's item icon is drawn with the art kit (gen_art_redraw.py); this one stays its block particle
        save(f'item/{name}.png', 16, 16, px)
    if name != 'balanced_shard':
        save(f'block/{name}.png', 16, 16, px)

def noise_tex(name, wid, hei, base, var, seed, lines=False):
    rnd = random.Random(seed)
    px = []
    for y in range(hei):
        for x in range(wid):
            f = 1.0 + (rnd.random() - 0.5) * var
            c = shade(base, f)
            if lines and (x % 8 == 0 or y % 8 == 0):
                c = shade(base, 0.7)
            px.append(c)
    save(f'model/{name}.png', wid, hei, px)

noise_tex('dynamo_base', 64, 32, (140, 100, 50), 0.25, 1, True)
noise_tex('essentia_dynamo_base', 64, 32, (70, 70, 95), 0.25, 2, True)
noise_tex('gold_ring', 64, 32, (240, 195, 70), 0.2, 3)
noise_tex('thaumium_ring', 64, 32, (155, 130, 205), 0.2, 4)
noise_tex('node_monitor', 64, 32, (84, 90, 104), 0.2, 5, True)
noise_tex('node_monitor_screen', 64, 32, (24, 52, 52), 0.15, 6, True)
noise_tex('node_monitor_screen_active', 64, 32, (255, 170, 40), 0.3, 7, True)
noise_tex('ethereal_shard', 32, 32, (175, 120, 255), 0.5, 8)

def effect_icon(name, rgb, glyph):
    px = canvas(18, 18)
    for y in range(18):
        for x in range(18):
            d = math.hypot(x - 8.5, y - 8.5)
            if d <= 8.2:
                px[y * 18 + x] = shade(rgb, 0.75 if d > 7 else 1.0)
    white = (255, 255, 255, 255)
    for x, y in glyph:
        put(px, 18, x, y, white)
    save(f'mob_effect/{name}.png', 18, 18, px)

def line(a, b):
    n = max(abs(b[0] - a[0]), abs(b[1] - a[1])) or 1
    return [(round(a[0] + (b[0] - a[0]) * i / n), round(a[1] + (b[1] - a[1]) * i / n)) for i in range(n + 1)]

effect_icon('vis_boost', (102, 51, 247), line((9, 4), (9, 14)) + line((5, 8), (9, 4)) + line((13, 8), (9, 4)))
effect_icon('vis_generation', (86, 79, 255), line((9, 4), (9, 14)) + line((4, 9), (14, 9)))
effect_icon('item_vacuum', (64, 64, 64), [(round(9 + math.cos(t / 3.0) * t / 3.0 * 0.9), round(9 + math.sin(t / 3.0) * t / 3.0 * 0.9)) for t in range(0, 20)])
effect_icon('static_shock', (175, 175, 255), line((10, 3), (6, 9)) + line((6, 9), (11, 9)) + line((11, 9), (7, 15)))
effect_icon('photosynthesis', (49, 182, 32), line((4, 13), (13, 4)) + line((6, 12), (6, 7)) + line((8, 10), (8, 5)) + line((10, 8), (14, 8)))

# the original TH-own GUI panel (LGPL), unchanged
copy_from_jar({'textures/gui/guidynamo.png': 'gui/vis_dynamo.png'})
print('H6-1 machines data done')

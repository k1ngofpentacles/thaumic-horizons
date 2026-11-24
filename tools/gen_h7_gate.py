"""H7-4: keystones, receptacle, gateways. Research planar_keystone (original cell 20,8; its construct page, the receptacle and keystone infusions),
the blank keystone infusion under pocket_plane, models (the 30 gateway frame models after BlockGatewayPortal.getIcon, the receptacle after
ModelReceptacle, the portal pane on vanilla's portal models), blockstates, loot, tags, aspects, art copied from the original (LGPL, CREDITS.md).
Lang: lang_h7_gate.py. Run from the module root via gen_all.py (after gen_h7_clouds.py).

TC4 -> Thaumaturge: Travel motus, Void vacuos, Eldritch alienis, Exchange permutatio, Mechanism machina, Aura auram, Magic praecantatio;
Quicksilver quicksilver; Balanced Shard tag c:balanced_shards; Void metal Ingot ingot_void; Advanced Alchemical Construct and Ancient Stone by id."""
import os, shutil, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

REF = '../../reference/unpacked/ThaumicHorizons-1.9.0/assets/thaumichorizons/textures'
SHARD = {'tag': 'c:balanced_shards'}
CONDUIT = {'item': f'{NS}:planar_conduit'}


def copy(src, dst):
    os.makedirs(os.path.dirname(os.path.abspath(dst)), exist_ok=True)
    shutil.copyfile(src, dst)


# ---------------------------------------------------------------- recipes (infusion instability: TC4 6 and 8, scaled by genlib.instab)
infusion('planar_keystone_from_pocket_plane', 'pocket_plane', [('motus', 32), ('vacuos', 32), ('permutatio', 16)], CONDUIT,
         [it('minecraft:quartz'), SHARD, it('minecraft:quartz'), SHARD, it('minecraft:quartz'), SHARD, it('minecraft:quartz'), SHARD], 6, 'planar_keystone')
infusion('planar_keystone', 'planar_keystone', [('motus', 24), ('vacuos', 24), ('alienis', 12)], it('minecraft:diamond'),
         [it('quicksilver'), SHARD, it('quicksilver'), SHARD], 6, 'planar_keystone')
infusion('keystone_receptacle', 'planar_keystone', [('vacuos', 32), ('motus', 24), ('machina', 24), ('alienis', 24)], CONDUIT,
         [it('minecraft:gold_ingot'), it('ingot_void'), it('minecraft:gold_ingot'), it('ingot_void'),
          it('minecraft:gold_ingot'), it('ingot_void'), it('minecraft:gold_ingot'), it('ingot_void')], 8, 'keystone_receptacle')

# ---------------------------------------------------------------- research: Planar Gateways (cell 20,8, warp 5, complexity 4 capped at 3)
entry('planar_keystone', 20, 8, f'{NS}:keystone_receptacle', [f'{NS}:pocket_plane'],
      [('motus', 15), ('vacuos', 12), ('auram', 9), ('alienis', 6), ('praecantatio', 3)],
      [f'{NS}:infusion/planar_keystone', f'{NS}:infusion/keystone_receptacle'], warp=5, meta=['hidden', 'spiky'], complexity=3)
# the gateway multiblock page: 5x5x1, rows top to bottom, each row x high to low (symmetric)
CA = f'{T}:advanced_alchemical_construct'
CS = f'{T}:stone_ancient'
CR = f'{NS}:keystone_receptacle'
cells = [CA, CS, CR, CS, CA] + [CS, '', '', '', CS] * 3 + [CA, CS, CS, CS, CA]
ent = r(f'data/{NS}/thaumaturge/research_entry/planar_keystone.json')
ent['stages'][-1]['construct'] = {'x_size': 5, 'y_size': 5, 'z_size': 1, 'cells': cells}
w(f'data/{NS}/thaumaturge/research_entry/planar_keystone.json', ent)

# ---------------------------------------------------------------- items and the portal pane
gen('planar_keystone')
copy(f'{REF}/items/keystone.png', os.path.join(ROOT, 'assets', NS, 'textures', 'item', 'planar_keystone.png'))
# tint index 0 on the single layer
w(f'assets/{NS}/models/item/planar_keystone.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{NS}:item/planar_keystone'}})

w(f'assets/{NS}/blockstates/planar_portal.json', {'variants': {
    'axis=x': {'model': 'minecraft:block/nether_portal_ns'}, 'axis=z': {'model': 'minecraft:block/nether_portal_ew'}}})

# ---------------------------------------------------------------- gateway frame models: a port of BlockGatewayPortal.getIcon (sides 0 down, 1 up, 2 north, 3 south, 4 west, 5 east)
TEX = {'TR': 'gateway_topright', 'TL': 'gateway_topleft', 'BR': 'gateway_bottomright', 'BL': 'gateway_bottomleft', 'topR': 'gateway_top2', 'topL': 'gateway_top',
       'R': 'gateway_right', 'L': 'gateway_left', 'B': 'gateway_bottom'}
for k, v in TEX.items():
    copy(f'{REF}/blocks/{v}.png', os.path.join(ROOT, 'assets', NS, 'textures', 'block', f'{v}.png'))


def left_side(x, side):
    return {2: 'R' if x else 'stone', 3: 'L' if x else 'lapiz', 4: 'stone' if x else 'L', 5: 'lapiz' if x else 'R'}.get(side, 'lapiz')


def right_side(x, side):
    return {2: 'L' if x else 'lapiz', 3: 'R' if x else 'stone', 4: 'lapiz' if x else 'R', 5: 'stone' if x else 'L'}.get(side, 'lapiz')


def bottom_side(x, side):
    return 'stone' if side == 0 else 'lapiz' if side == 1 else 'B'


def corner(md, side, x, top, left):
    """The four corner cells: top = row 0, left = column -2. Corner icons by side (original cases 0, 4, 10, 14)."""
    a, b = ('TR', 'TL') if (top and left) else ('TL', 'TR') if top else ('BR', 'BL') if left else ('BL', 'BR')
    # cases 0/10 (top) have down=lapiz, up=stone; 4/14 (bottom) have down=stone, up=lapiz
    if side == 0:
        return 'stone' if not top else 'lapiz'
    if side == 1:
        return 'lapiz' if not top else 'stone'
    if side == 2:
        return a if x else 'stone'
    if side == 3:
        return b if x else 'stone'
    if side == 4:
        return 'stone' if x else b
    if side == 5:
        return 'stone' if x else a
    return None


def icon(md, side, x):
    if md == 0:
        return corner(md, side, x, True, True) or left_side(x, side)
    if md in (1, 2, 3):
        return left_side(x, side)
    if md == 4:
        return corner(md, side, x, False, True) or 'lapiz'
    if md == 5:
        return {0: 'lapiz', 1: 'stone', 2: 'topR' if x else 'stone', 3: 'topL' if x else 'stone', 4: 'stone' if x else 'topL', 5: 'stone' if x else 'topR'}[side]
    if md in (6, 7, 9):
        return bottom_side(x, side)
    if md == 8:
        return {0: 'lapiz', 1: 'stone', 2: 'topL' if x else 'stone', 3: 'topR' if x else 'stone', 4: 'stone' if x else 'topR', 5: 'stone' if x else 'topL'}[side]
    if md == 10:
        return corner(md, side, x, True, False) or right_side(x, side)
    if md in (11, 12, 13):
        return right_side(x, side)
    return corner(md, side, x, False, False) or 'lapiz'


TEXMAP = {k: f'{NS}:block/{v}' for k, v in TEX.items()}
TEXMAP['stone'] = f'{T}:block/ancient_stone_0'
TEXMAP['lapiz'] = 'minecraft:block/lapis_block'
SIDES = ['down', 'up', 'north', 'south', 'west', 'east']
variants = {}
for part in range(15):
    for x in (True, False):
        name = f'planar_gateway_{part}_{"x" if x else "z"}'
        used = {icon(part, s, x) for s in range(6)}
        w(f'assets/{NS}/models/block/{name}.json', {
            'textures': {**{k: TEXMAP[k] for k in used}, 'particle': TEXMAP['stone']},
            'elements': [{'from': [0, 0, 0], 'to': [16, 16, 16], 'faces': {SIDES[s]: {'texture': '#' + icon(part, s, x)} for s in range(6)}}]})
        variants[f'axis={"x" if x else "z"},part={part}'] = {'model': f'{NS}:block/{name}'}
w(f'assets/{NS}/blockstates/planar_gateway.json', {'variants': variants})

# ---------------------------------------------------------------- receptacle model (ModelReceptacle: 64x64, bars 4 thick; x -8..8 -> 0..16)
copy(f'{REF}/models/receptacle.png', os.path.join(ROOT, 'assets', NS, 'textures', 'block', 'keystone_receptacle.png'))


def unwrap(u, v, dx, dy, dz, tint=False):
    faces = {
        'up': [u + dz, v, u + dz + dx, v + dz], 'down': [u + dz + dx, v, u + dz + 2 * dx, v + dz],
        'west': [u, v + dz, u + dz, v + dz + dy], 'north': [u + dz, v + dz, u + dz + dx, v + dz + dy],
        'east': [u + dz + dx, v + dz, u + 2 * dz + dx, v + dz + dy], 'south': [u + 2 * dz + dx, v + dz, u + 2 * dz + 2 * dx, v + dz + dy]}
    out = {}
    for f, uv in faces.items():
        out[f] = {'uv': uv, 'texture': '#tex'}
        if tint:
            out[f]['tintindex'] = 0
    return out


def bar(x, y, z, dx, dy, dz, u, v, tint=False):
    return {'from': [x, y, z], 'to': [x + dx, y + dy, z + dz], 'faces': unwrap(u, v, dx, dy, dz, tint)}


frame = []
for y in (0, 12):
    for x in (0, 12):
        for z in (0, 12):
            frame.append(bar(x, y, z, 4, 4, 4, 0, 0))                    # corners
    for z in (0, 12):
        frame.append(bar(4, y, z, 8, 4, 4, 0, 8))                        # bars along x
    for x in (0, 12):
        frame.append(bar(x, y, 4, 4, 4, 8, 0, 28))                       # bars along z
for x in (0, 12):
    for z in (0, 12):
        frame.append(bar(x, 4, z, 4, 8, 4, 0, 16))                       # verticals
key = bar(4, 4, 4, 8, 8, 8, 24, 0, tint=True)
for name, extra in (('keystone_receptacle_empty', []), ('keystone_receptacle_full', [key])):
    w(f'assets/{NS}/models/block/{name}.json', {'parent': 'minecraft:block/block', 'texture_size': [64, 64],
                                                'textures': {'tex': f'{NS}:block/keystone_receptacle', 'particle': f'{NS}:block/keystone_receptacle'},
                                                'elements': frame + extra})
w(f'assets/{NS}/blockstates/keystone_receptacle.json', {'variants': {
    'keystone=false': {'model': f'{NS}:block/keystone_receptacle_empty'}, 'keystone=true': {'model': f'{NS}:block/keystone_receptacle_full'}}})
w(f'assets/{NS}/models/item/keystone_receptacle.json', {'parent': f'{NS}:block/keystone_receptacle_empty'})
drop_self_loot('keystone_receptacle')

# ---------------------------------------------------------------- tags and aspects
cur = r('data/minecraft/tags/block/mineable/pickaxe.json')
for n in ('keystone_receptacle', 'planar_gateway'):
    if f'{NS}:{n}' not in cur['values']:
        cur['values'].append(f'{NS}:{n}')
w('data/minecraft/tags/block/mineable/pickaxe.json', cur)
add_item_aspects('planar_keystone', [('motus', 8), ('vacuos', 8), ('alienis', 4)])
add_item_aspects('keystone_receptacle', [('vacuos', 12), ('motus', 10), ('machina', 10), ('alienis', 10)])
print('H7-4 gate data done')

"""H1-6 (vat look): the vat's block states, models and original art, picked by position as the original's BlockVatRender and
BlockVatSolidRender did. Run from the module root (via gen_all.py, after gen_h1_vat.py: this file replaces its simple vat states).

Positions: slot = compass side of the controller (n = -z, e = +x), see VatSlot. The original's (dx, dz) is controller minus block,
so its dx = -1 is our east. Glass shows only its outer faces (the six edge-aware glass textures: upper layer vattop*, lower layer
vatbottom*), plus a flat water skin 4/16 inside each outer face (the original drew water-textured quads at bounds 0.75); no inner
glass faces, so the tank has no seams."""
import sys, os
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

PLANKS = 'thaumaturge:block/plank_greatwood'
TEX = {  # original file -> our texture name (block/vat_<name>.png)
    'vattop': 'glass_top', 'vattopleft': 'glass_top_left', 'vattopright': 'glass_top_right',
    'vatbottom': 'glass_bottom', 'vatbottomleft': 'glass_bottom_left', 'vatbottomright': 'glass_bottom_right',
    'vatlidcenter': 'lid_side', 'vatlidleftright': 'lid_corner', 'vatlidtopcenter': 'lid_top',
    'vatbasecenter': 'base_bottom', 'vatbaseleftright': 'base_corner', 'vatbasesidecenter': 'base_side', 'vatbasesidebottom': 'base_connector',
    'vatinnercenter': 'inner_centre', 'vatinnerposx': 'inner_pos_x', 'vatinnernegx': 'inner_neg_x',
    'vatinnerposz': 'inner_pos_z', 'vatinnernegz': 'inner_neg_z',
    'vatinnercornera': 'inner_corner_a', 'vatinnercornerb': 'inner_corner_b', 'vatinnercornerc': 'inner_corner_c', 'vatinnercornerd': 'inner_corner_d',
}
copy_from_jar({f'textures/blocks/{k}.png': f'block/vat_{v}.png' for k, v in TEX.items()})
copy_from_jar({'textures/gui/guivat.png': 'gui/guivat.png'})
# drop the stand-in textures of H1-3
for old in ('glass', 'connector', 'lid', 'inner', 'floor'):
    p = os.path.join(A, 'textures/block', f'vat_{old}.png')
    if os.path.exists(p):
        os.remove(p)
# the water skin: one flat strong blue, translucent, so the occupant reads through it (the reference's tank is a flat light blue)
write_png(os.path.join(A, 'textures/block/vat_water.png'), 16, 16, [(24, 84, 255, 150)] * 256)

def t(name):
    return f'{NS}:block/vat_{name}'

SLOTS = ['c', 'n', 'ne', 'e', 'se', 's', 'sw', 'w', 'nw']
CORNERS = {'se': 'd', 'ne': 'c', 'sw': 'a', 'nw': 'b'}            # inner corner letter (original: (-1,-1)=D, (-1,1)=C, (1,-1)=A, (1,1)=B)
EDGE_INNER = {'s': 'pos_z', 'n': 'neg_z', 'e': 'pos_x', 'w': 'neg_x'}

def cube(name, faces):
    full = {d: faces.get(d, PLANKS) for d in ('up', 'down', 'north', 'south', 'east', 'west')}
    w(f'assets/{NS}/models/block/{name}.json', {'parent': 'minecraft:block/cube', 'textures': {'particle': full['north'], **full}})
    return f'{NS}:block/{name}'

# ---------------------------------------------------------------- planks parts
def solid_model(role, slot, low):
    corner, edge = slot in CORNERS, slot in EDGE_INNER
    if role == 'controller':
        return cube('vat_controller', {'up': t('lid_top'), 'down': t('inner_centre')})
    if role == 'base_centre':
        return cube('vat_base_centre', {k: t('base_side') for k in ('north', 'south', 'east', 'west')} | {'down': t('base_bottom'), 'up': t('inner_centre')})
    if role == 'connector' and edge:
        return cube(f'vat_connector_{slot}', {k: t('base_side') for k in ('north', 'south', 'east', 'west')}
                    | {'down': t('base_connector'), 'up': t('inner_' + EDGE_INNER[slot])})
    if role == 'shell' and corner and low:
        return cube(f'vat_base_corner_{slot}', {k: t('base_corner') for k in ('north', 'south', 'east', 'west')}
                    | {'down': t('base_bottom'), 'up': t('inner_corner_' + CORNERS[slot])})
    if role == 'shell' and corner:
        return cube(f'vat_lid_corner_{slot}', {k: t('lid_corner') for k in ('north', 'south', 'east', 'west')}
                    | {'down': t('inner_corner_' + CORNERS[slot])})
    if role == 'shell' and edge:
        return cube(f'vat_lid_edge_{slot}', {k: t('lid_side') for k in ('north', 'south', 'east', 'west')} | {'down': t('inner_' + EDGE_INNER[slot])})
    return cube('vat_shell', {})   # combinations that never occur

variants = {}
for role in ('connector', 'shell', 'base_centre', 'controller'):
    for slot in SLOTS:
        for low in ('true', 'false'):
            variants[f'low={low},role={role},slot={slot}'] = {'model': solid_model(role, slot, low == 'true')}
w(f'assets/{NS}/blockstates/vat_solid.json', {'variants': variants})

# ---------------------------------------------------------------- glass
# outer faces by slot: (direction, texture side) where the side is 'left' (frame at its left edge) or 'right', seen from outside;
# the corner pieces carry the frame on the corner edge (original: east cell: east face TL, south face TR).
GLASS_FACES = {
    'se': [('east', 'left'), ('south', 'right')], 'sw': [('west', 'right'), ('south', 'left')],
    'nw': [('west', 'left'), ('north', 'right')], 'ne': [('east', 'right'), ('north', 'left')],
    's': [('south', None)], 'n': [('north', None)], 'e': [('east', None)], 'w': [('west', None)],
}
# water skin planes (inset 4/16 from the outer face); corner planes stop where the other plane starts
SKIN = {
    'se': [('east', [12, 0, 0], [12, 16, 12]), ('south', [0, 0, 12], [12, 16, 12])],
    'sw': [('west', [4, 0, 0], [4, 16, 12]), ('south', [4, 0, 12], [16, 16, 12])],
    'nw': [('west', [4, 0, 4], [4, 16, 16]), ('north', [4, 0, 4], [16, 16, 4])],
    'ne': [('east', [12, 0, 4], [12, 16, 16]), ('north', [0, 0, 4], [12, 16, 4])],
    's': [('south', [0, 0, 12], [16, 16, 12])], 'n': [('north', [0, 0, 4], [16, 16, 4])],
    'e': [('east', [12, 0, 0], [12, 16, 16])], 'w': [('west', [4, 0, 0], [4, 16, 16])],
}

def glass_model(slot, upper):
    base = 'glass_top' if upper else 'glass_bottom'
    name = f'vat_glass_{"upper" if upper else "lower"}_{slot}'
    textures = {'water': t('water'), 'particle': t(base), 'g': t(base), 'gl': t(base + '_left'), 'gr': t(base + '_right')}
    elements = []
    face_obj = {}
    for d, side in GLASS_FACES[slot]:
        face_obj[d] = {'texture': '#g' if side is None else ('#gl' if side == 'left' else '#gr')}
    elements.append({'from': [0, 0, 0], 'to': [16, 16, 16], 'shade': False, 'faces': face_obj})
    for d, f, to in SKIN[slot]:
        elements.append({'from': f, 'to': to, 'shade': False, 'faces': {d: {'texture': '#water'}}})
    w(f'assets/{NS}/models/block/{name}.json', {'ambientocclusion': False, 'textures': textures, 'render_type': 'minecraft:translucent', 'elements': elements})
    return f'{NS}:block/{name}'

gv = {}
for slot in SLOTS:
    for upper in ('true', 'false'):
        gv[f'slot={slot},upper={upper}'] = {'model': glass_model(slot if slot in GLASS_FACES else 's', upper == 'true')}
w(f'assets/{NS}/blockstates/vat.json', {'variants': gv})
w(f'assets/{NS}/models/block/vat.json', {'parent': f'{NS}:block/vat_glass_upper_s'})
for old in ('vat_connector', 'vat_shell_unused'):
    pass
print('H1-6 vat look done')

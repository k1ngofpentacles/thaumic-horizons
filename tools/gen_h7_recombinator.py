"""H7-6: the Teleological Recombinator. Research entry `recombinator` (original cell 12,8), its infusion recipe, the block model built from the original
ModelRecombinator boxes (Horizons code, LGPL; texture models/recombinator.png copied from the original jar, Horizons-own art), blockstate, loot, item
model and item aspects. Lang: lang_h7_recombinator.py. Run from the module root via gen_all.py (after gen_h7_rift.py).

TC4 -> Thaumaturge: Vis Filter -> filter, Node Transducer / Node Stabilizer by their ids, Primordial Pearl -> primordial_pearl, the Planar Conduit is ours.

The model: the original rendered ModelRecombinator unflipped (translate x+0.5, y-0.5, z+0.5, no scale), so its model y axis points UP in the world and
the plate (y 20..24) is the top of the block with the claws and the cap hanging below it, over the node. Every box is converted with the original
ModelBox UV layout (mirror on); the per-face uv is derived from the quad vertices, so the texture lands as it did in 1.7.10. The pearl bobs in the
renderer, so the block model leaves it out and the item model includes it."""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

CONDUIT = {'item': f'{NS}:planar_conduit'}

# ---------------------------------------------------------------- research and recipe
entry('recombinator', 12, 8, f'{NS}:recombinator', [f'{NS}:planar_theory', f'{T}:primordial_pearl'], [('auram', 4), ('permutatio', 4), ('fabrico', 4)],
      [f'{NS}:infusion/recombinator'], meta=['hidden'], complexity=3, stages=3)
FILTER = it('filter')
infusion('recombinator', 'recombinator', [('permutatio', 32), ('auram', 20), ('fabrico', 32), ('potentia', 32)], it('primordial_pearl'),
         [FILTER, CONDUIT, FILTER, it('node_transducer'), FILTER, CONDUIT, FILTER, it('node_stabilizer')], 9, 'recombinator')
add_item_aspects('recombinator', [('permutatio', 16), ('auram', 8), ('fabrico', 16), ('potentia', 16)])

# ---------------------------------------------------------------- the model
# (name, texU, texV, w, h, d, x, y, z) from ModelRecombinator, model pixels; the texture is 64 x 64
PARTS = [
    ('base', 0, 0, 16, 4, 16, -8, 20, -8),
    ('pearl', 0, 20, 4, 4, 4, -2, 14, -2),
    ('claw1a', 0, 28, 2, 8, 1, -1, 12, 7),
    ('claw2a', 0, 28, 2, 8, 1, -1, 12, -8),
    ('claw3a', 6, 28, 1, 8, 2, -8, 12, -1),
    ('claw4a', 6, 28, 1, 8, 2, 7, 12, -1),
    ('enda', 0, 48, 4, 2, 4, -2, 8, -2),
    ('shape1', 0, 38, 8, 2, 8, -4, 10, -4),
    ('claw1b', 0, 54, 2, 1, 4, -1, 11, 4),
    ('claw2b', 0, 54, 2, 1, 4, -1, 11, -8),
    ('claw3b', 0, 59, 4, 1, 2, 4, 11, -1),
    ('claw4b', 0, 59, 4, 1, 2, -8, 11, -1),
]
# vanilla FaceInfo vertex order per face: (x, y, z), each 0 = min, 1 = max
FACE_VERTS = {
    'down': [(0, 0, 1), (0, 0, 0), (1, 0, 0), (1, 0, 1)],
    'up': [(0, 1, 0), (0, 1, 1), (1, 1, 1), (1, 1, 0)],
    'north': [(1, 1, 0), (1, 0, 0), (0, 0, 0), (0, 1, 0)],
    'south': [(0, 1, 1), (0, 0, 1), (1, 0, 1), (1, 1, 1)],
    'west': [(0, 1, 0), (0, 0, 0), (0, 0, 1), (0, 1, 1)],
    'east': [(1, 1, 1), (1, 0, 1), (1, 0, 0), (1, 1, 0)],
}

def model_box(tx, ty, w, h, d, ox, oy, oz, mirror=True):
    """The 1.7.10 ModelBox: six quads of four (position, u, v) vertices, positions in model pixels."""
    x1, y1, z1 = ox, oy, oz
    x2, y2, z2 = ox + w, oy + h, oz + d
    if mirror:
        x1, x2 = x2, x1
    p7, p0, p1, p2 = (x1, y1, z1), (x2, y1, z1), (x2, y2, z1), (x1, y2, z1)
    p3, p4, p5, p6 = (x1, y1, z2), (x2, y1, z2), (x2, y2, z2), (x1, y2, z2)
    quads = [
        ([p4, p0, p1, p5], (tx + d + w, ty + d, tx + d + w + d, ty + d + h)),
        ([p7, p3, p6, p2], (tx, ty + d, tx + d, ty + d + h)),
        ([p4, p3, p7, p0], (tx + d, ty, tx + d + w, ty + d)),
        ([p1, p2, p6, p5], (tx + d + w, ty, tx + d + w + w, ty + d)),
        ([p0, p7, p2, p1], (tx + d, ty + d, tx + d + w, ty + d + h)),
        ([p3, p4, p5, p6], (tx + d + w + d, ty + d, tx + d + w + d + w, ty + d + h)),
    ]
    out = []
    for verts, (u1, v1, u2, v2) in quads:
        uvs = [(u2, v1), (u1, v1), (u1, v2), (u2, v2)]
        out.append([(verts[i], uvs[i]) for i in range(4)])
    return out

def world(p):
    """Model pixel -> block pixel (the renderer translated by 0.5, -0.5, 0.5 blocks)."""
    return (p[0] + 8, p[1] - 8, p[2] + 8)

def element(part):
    name, tx, ty, w, h, d, ox, oy, oz = part
    quads = model_box(tx, ty, w, h, d, ox, oy, oz)
    lo = world((ox, oy, oz))
    hi = world((ox + w, oy + h, oz + d))
    faces = {}
    for face, order in FACE_VERTS.items():
        corners = [tuple(hi[a] if bit else lo[a] for a, bit in enumerate(c)) for c in order]
        uv_at = None
        for quad in quads:
            pts = {world(p): uv for p, uv in quad}
            if all(c in pts for c in corners):
                uv_at = [pts[c] for c in corners]
                break
        assert uv_at, (name, face)
        (u0, v0), (u1, v1), (u2, v2), (u3, v3) = uv_at
        assert u1 == u0 and v1 == v2 and u3 == u2 and v3 == v0, (name, face, uv_at)
        faces[face] = {'uv': [u0 / 4, v0 / 4, u2 / 4, v2 / 4], 'texture': '#tex'}
    return {'name': name, 'from': list(lo), 'to': list(hi), 'faces': faces}

elements = [element(p) for p in PARTS]
body = [e for e in elements if e['name'] != 'pearl']
tex = {'tex': f'{NS}:block/recombinator', 'particle': f'{NS}:block/recombinator'}
w(f'assets/{NS}/models/block/recombinator.json', {'parent': 'minecraft:block/block', 'textures': tex, 'elements': body})
w(f'assets/{NS}/models/item/recombinator.json', {'parent': 'minecraft:block/block', 'textures': tex, 'elements': elements,
  'display': {'gui': {'rotation': [30, 225, 0], 'scale': [0.8, 0.8, 0.8]}, 'ground': {'scale': [0.5, 0.5, 0.5]}}})
w(f'assets/{NS}/blockstates/recombinator.json', {'variants': {'powered=false': {'model': f'{NS}:block/recombinator'}, 'powered=true': {'model': f'{NS}:block/recombinator'}}})
drop_self_loot('recombinator')

# ---------------------------------------------------------------- art: the original texture (Horizons-own, LGPL)
copy_from_jar({'textures/models/recombinator.png': 'block/recombinator.png'})

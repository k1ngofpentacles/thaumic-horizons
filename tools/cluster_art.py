"""Art of the Balanced Crystal Cluster (look agent; called from gen_h7_cluster.py): our own model and texture.

What it is: six small crystals grown together on one face, one of each primal (TC4's mixed cluster showed one colour per
crystal), four-sided prisms with a point, standing a little apart and leaning outward, the tallest (ordo) in the middle.
The host's own clusters are a mesh loader with ONE texture shared by every shard and one tint, so it cannot show six
colours per cluster; this is an element model of the same kind of shape (prisms with points, nothing copied), turned by
the blockstate's facing like a vanilla cluster.

Texture (16 x 16): one 2 px column pair per primal in the art kit's crystal ramps. Rows 0-7 are the lit faces (light from
the top left: north and west), rows 8-15 the shaded faces (south and east); each strip runs light at the point to dark at
the root, with a brighter left edge. The top-left pixel of each pair is the point's highlight.
"""
import os, sys

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', '..', 'tools', 'art-style'))
from artkit import tone as kit_tone

PRIMALS = ['crystal_aer', 'crystal_ignis', 'crystal_aqua', 'crystal_terra', 'crystal_ordo', 'crystal_perditio']
LIT = ([5, 4, 4, 3, 3, 3, 2, 2], [4, 4, 3, 3, 3, 2, 2, 1])       # edge column, inner column
SHADE = ([3, 3, 3, 2, 2, 2, 1, 1], [3, 2, 2, 2, 1, 1, 1, 0])

# colour index, footprint x0 z0 (3 x 3 px), height, lean (axis, degrees) or None
CRYSTALS = [
    (4, 7, 6, 9, None),             # ordo, the tall one in the middle
    (1, 3, 4, 6, ('z', 22.5)),      # ignis
    (2, 10, 3, 5, ('x', -22.5)),    # aqua
    (3, 11, 9, 7, ('z', -22.5)),    # terra
    (0, 4, 10, 5, ('x', 22.5)),     # aer
    (5, 8, 12, 3, None),            # perditio, a stub at the edge
]


def texture():
    px = [(0, 0, 0, 0)] * 256
    for i, material in enumerate(PRIMALS):
        for col in range(2):
            for row in range(8):
                px[row * 16 + 2 * i + col] = kit_tone(material, LIT[col][row])[:3] + (255,)
                px[(8 + row) * 16 + 2 * i + col] = kit_tone(material, SHADE[col][row])[:3] + (255,)
    return px


def _box(i, frm, to, lean, origin, point):
    u = 2 * i
    rows = (0, 2) if point else (1, 8)       # the point takes the two lightest rows
    lit = {'uv': [u, rows[0], u + 2, rows[1]], 'texture': '#crystal'}
    shade = {'uv': [u, 8 + rows[0], u + 2, 8 + rows[1]], 'texture': '#crystal'}
    el = {'from': frm, 'to': to, 'faces': {'north': lit, 'west': lit, 'south': shade, 'east': shade,
                                           'up': {'uv': [u, 0, u + 1, 1], 'texture': '#crystal'},
                                           'down': {'uv': [u + 1, 15, u + 2, 16], 'texture': '#crystal'}}}
    if lean:
        el['rotation'] = {'origin': origin, 'axis': lean[0], 'angle': lean[1]}
    return el


def model(ns, name):
    elements = []
    for i, x, z, h, lean in CRYSTALS:
        origin = [x + 1.5, 0, z + 1.5]
        elements.append(_box(i, [x, 0, z], [x + 3, h, z + 3], lean, origin, False))
        elements.append(_box(i, [x + 0.5, h, z + 0.5], [x + 2.5, h + 1, z + 2.5], lean, origin, True))    # shoulder
        elements.append(_box(i, [x + 1, h + 1, z + 1], [x + 2, h + 2.5, z + 2], lean, origin, True))      # point
    return {'parent': 'minecraft:block/block', 'ambientocclusion': False,
            'textures': {'crystal': f'{ns}:block/{name}', 'particle': f'{ns}:block/{name}'}, 'elements': elements}


def icon():
    """Item icon, flat like the host's crystal items: the same six crystals seen three-quarter from the front, the tall
    ordo crystal in the middle, ignis and aqua leaning out behind, aer and terra in front, the perditio stub between."""
    from artkit import Sprite
    return Sprite([
        '................',
        '.......oo.......',
        '......oooo......',
        '......oooo..a...',
        '..i...oooo.aaa..',
        '.iii..oooo.aaa..',
        '.iii..oooopaaa..',
        '.iiii.ooooppaa..',
        '..iii.oooopptt..',
        '..iiiyyooopttt..',
        '...iyyyyoottttt.',
        '...iyyyyoottttt.',
        '....yyyyotttt...',
        '....yyyy.ttt....',
        '.....yy.........',
        '................',
    ], {'o': 'crystal_ordo', 'i': 'crystal_ignis', 'a': 'crystal_aqua', 't': 'crystal_terra', 'y': 'crystal_aer',
        'p': 'crystal_perditio'}, seed=6)


def write(assets, ns, name, w, write_png):
    """Writes the block texture and model, and the item's icon and model (a flat icon, as the host's crystal items)."""
    write_png(os.path.join(assets, 'textures', 'block', f'{name}.png'), 16, 16, texture())
    w(f'assets/{ns}/models/block/{name}.json', model(ns, name))
    icon().save(os.path.join(assets, 'textures', 'item', f'{name}.png'))
    w(f'assets/{ns}/models/item/{name}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{ns}:item/{name}'}})

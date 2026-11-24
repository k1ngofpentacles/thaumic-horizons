"""H7-1b: wisp essence (the original's "ethereal essence", Thaumcraft 4 ItemWispEssence; Thaumaturge has no such item). One item with an aspect
component, tinted by the aspect colour (layer0 is drawn grey), in item tag c:wisp_essences, with data-map aspects. Art is drawn here (nothing
Thaumcraft-derived; never TC4's wispy.png). Dropped by wisps through planar/WispDrops; used by the Planar Conduit (tag) and the Ethereal
Shard. Run from the module root via gen_all.py (after gen_h7_rift.py). Lang: lang_h7_wisp.py."""
import math, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *


def icon():
    """A grey wisp: a bright core with a soft halo and a curling tail, tinted by the aspect colour at render time."""
    px = [(0, 0, 0, 0)] * 256

    def put(x, y, v, a=255):
        if 0 <= x < 16 and 0 <= y < 16:
            old = px[y * 16 + x]
            if a > old[3]:
                px[y * 16 + x] = (v, v, v, a)

    cx, cy = 8.5, 6.5
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - cx, y - cy)
            if d < 4.6:
                put(x, y, int(255 - d * 18), int(255 * max(0.0, 1.0 - max(0.0, d - 2.2) / 2.6)))
    # the tail: a curl that thins towards the bottom left
    for i in range(0, 14):
        t = i / 13.0
        x = 7 - 5.5 * t + 2.0 * math.sin(t * 5.0)
        y = 9 + 6.0 * t
        v = int(215 - 90 * t)
        a = int(235 * (1 - t) ** 0.8)
        put(int(round(x)), int(round(y)), v, a)
        if t < 0.55:
            put(int(round(x)) + 1, int(round(y)), v - 25, a // 2)
    for x, y in ((8, 5), (9, 5), (8, 6)):
        put(x, y, 255)
    return px


write_png(os.path.join(A, 'textures', 'item/wisp_essence.png'), 16, 16, icon())
w(f'assets/{NS}/models/item/wisp_essence.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{NS}:item/wisp_essence'}})
w('data/c/tags/item/wisp_essences.json', {'replace': False, 'values': [f'{NS}:wisp_essence']})
add_item_aspects('wisp_essence', [('auram', 2), ('volatus', 2), ('spiritus', 2)])
print('H7-1b wisp essence data done')

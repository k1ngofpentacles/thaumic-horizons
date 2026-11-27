"""Our own redraws of the textures that used to be copied from the 1.7.10 originals and were Thaumcraft-4-derived art
(asset cleanup, 2026-11-24): drawn here from scratch with new silhouettes, kept at the old paths and sizes. Run from the
module root (via gen_all.py). Generators that used to copy these files no longer do."""
import sys, os
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *
# the workspace art kit (tools/art-style): every item icon below is drawn with it
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', '..', 'tools', 'art-style'))
from artkit import Sprite, strip, tone as kit_tone


def hx(s, a=255):
    return (int(s[0:2], 16), int(s[2:4], 16), int(s[4:6], 16), a)


def noise(x, y, s=0):
    n = (x * 73856093) ^ (y * 19349663) ^ (s * 83492791)
    n = (n ^ (n >> 13)) * 1274126177
    return ((n ^ (n >> 16)) & 0xffff) / 65535.0


def tone(c, k):
    return (max(0, min(255, int(c[0] * k))), max(0, min(255, int(c[1] * k))), max(0, min(255, int(c[2] * k))), c[3])


class Canvas:
    def __init__(self, wid, hei):
        self.w, self.h = wid, hei
        self.px = [(0, 0, 0, 0)] * (wid * hei)

    def set(self, x, y, c):
        if 0 <= x < self.w and 0 <= y < self.h:
            self.px[y * self.w + x] = c

    def get(self, x, y):
        return self.px[y * self.w + x]

    def fill_spans(self, spans, shader, outline):
        """spans: [(y, x0, x1 inclusive)]; shader(x, y, span_index) -> colour; edge pixels get the outline colour."""
        inside = set()
        for y, x0, x1 in spans:
            for x in range(x0, x1 + 1):
                inside.add((x, y))
        for i, (y, x0, x1) in enumerate(spans):
            for x in range(x0, x1 + 1):
                edge = any((x + dx, y + dy) not in inside for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
                self.set(x, y, outline if edge else shader(x, y, i))

    def sprite(self, rows, pal):
        for y, row in enumerate(rows):
            for x, ch in enumerate(row):
                if ch != '.':
                    self.set(x, y, pal[ch])

    def save(self, rel):
        write_png(os.path.join(A, 'textures', rel), self.w, self.h, self.px)


def centred(rows):
    """[(y, width)] -> spans centred on a 16 wide icon."""
    return [(y, (16 - wd) // 2, (16 - wd) // 2 + wd - 1) for y, wd in rows]


# ================================================================ art pass 2026-11-27: icons drawn with the workspace art kit
# (tools/art-style/artkit.py: hue-shifted material ramps, top-left light, outline in each material's own dark tones).
# Horizons icons sit among the inherited 1.9.0 art, so they take the softer grain (README "leans toward its neighbours").
SOFT = 0.08


def item_png(name):
    return os.path.join(A, 'textures', 'item', name + '.png')


# animated golem: a palm-sized fired-clay figurine, stood upright and turned a little to its right; ember eyes, a rune pressed in the chest
def animated_golem():
    s = Sprite([
        '................',
        '....cccccc......',
        '...cccccccc.....',
        '...cccccccc.....',
        '...cccccccc.....',
        '....cccccc......',
        '..ccccccccccc...',
        '.ccccccccccccc..',
        '.ccc.cccccc.ccc.',
        '.ccc.cccccc.ccc.',
        '.cc..cccccc..cc.',
        '.....cccccc.....',
        '.....ccc.ccc....',
        '....cccc.ccc....',
        '....cccc.cccc...',
        '................',
    ], {'c': 'clay'}, grain=0.04, seed=3)
    for x in range(4, 10):                                   # the shadowed brow, two lit eyes in it
        s.detail(x, 3, kit_tone('clay', 1))
    s.detail(5, 3, kit_tone('ember', 5)).detail(8, 3, kit_tone('ember', 5))
    for x, y in ((7, 7), (6, 8), (8, 8), (7, 9)):            # the chest rune, a small pressed lozenge
        s.detail(x, y, kit_tone('clay', 1))
    s.detail(7, 8, kit_tone('ember', 3))
    s.save(item_png('animated_golem'))


# golem powder: a loose heap of amber dust poured on a surface, seen from a little above; motes of light lift off it (8 frames)
def golem_powder():
    heap = [
        '................',
        '................',
        '................',
        '................',
        '................',
        '................',
        '................',
        '......dd........',
        '.....dddd.......',
        '....dddddd..d...',
        '...ddddddddd....',
        '..ddddddddddd...',
        '.dddddddddddddd.',
        '.dddddddddddddd.',
        '...ddddddddd....',
        '................',
    ]
    twinkles = [(5, 5), (9, 3), (12, 6), (3, 8), (13, 3), (7, 2), (4, 4), (11, 8)]
    frames = []
    for f in range(8):
        s = Sprite(heap, {'d': 'dust'}, grain=SOFT, seed=11, shiny='')
        for x, y in ((6, 9), (9, 11), (4, 12), (11, 12)):     # brighter grains that stay put
            s.detail(x, y, kit_tone('dust', 5))
        for k in range(3):
            tx, ty = twinkles[(f + k * 3) % 8]
            s.detail(tx, ty, kit_tone('crystal_aer', 5))
            if k == 0:                                         # the leading mote is a small cross
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    s.detail(tx + dx, ty + dy, kit_tone('dust', 4))
        frames.append(s)
    strip(frames, item_png('golem_powder'))


# ---------------------------------------------------------------- blast phials: the host phial (referenced) with our own liquid layer
def phial_liquid(grey):
    c = Canvas(16, 16)
    if grey:
        liq, liq_d, liq_h = hx('d6d6d6'), hx('9c9c9c'), hx('ffffff')
    else:
        liq, liq_d, liq_h = hx('b02a30'), hx('6e1519'), hx('e8666a')
    for y in range(8, 14):
        for x in range(5, 11):
            c.set(x, y, liq_h if (x == 6 and y > 8) else (liq_d if x >= 9 else liq))
    for x in range(5, 11):
        c.set(x, 8, liq_h)
    name = 'blast_phial_liquid' if grey else 'blast_phial_blood_liquid'
    c.save('item/%s.png' % name)
    # tintindex 1 on the grey liquid (ToolsClient colours it by the potion); the blood one is plain
    layer1 = {'layer1': '%s:item/%s' % (NS, name)}
    for item in (('blast_phial',) if grey else ('blast_phial_blood',)):
        w('assets/%s/models/item/%s.json' % (NS, item), {'parent': 'minecraft:item/generated',
            'textures': dict({'layer0': 'thaumaturge:item/phial'}, **layer1)})


# chocolate bar: a moulded bar of squares, held on the diagonal, its foil wrapper peeled back from the top-right half
def chocolate_bar():
    s = Sprite([
        '................',
        '.........hhh....',
        '........hhhhhh..',
        '.......hhhhhhhh.',
        '......hhhhhhhhh.',
        '.....hhhhhhhhh..',
        '....ffhhhhhhh...',
        '...ffffhhhhh....',
        '..ffffffhhh.....',
        '.ffffffffh......',
        '.ffffffff.......',
        '.fffffff........',
        '..fffff.........',
        '...fff..........',
        '................',
        '................',
    ], {'h': 'chocolate', 'f': 'foil'}, grain=SOFT, seed=5)
    for x, y in ((8, 3), (9, 4), (10, 5), (11, 6), (11, 2), (12, 3), (13, 4),      # grooves across the bar
                 (10, 3), (8, 5), (7, 6), (12, 4), (11, 5), (9, 7)):                 # and along it
        s.detail(x, y, kit_tone('chocolate', 1))
    for x, y in ((4, 8), (3, 10), (5, 11)):                     # creases in the foil
        s.detail(x, y, kit_tone('foil', 2))
    s.save(item_png('chocolate_bar'))


# ---------------------------------------------------------------- chocolate bucket: the vanilla bucket (referenced) with our own chocolate fill layer
def chocolate_bucket():
    c = Canvas(16, 16)
    milk, milk_d, milk_h = hx('7a4a30'), hx('55321f'), hx('9a6444')
    for y in (4, 5):
        for x in range(5, 11):
            c.set(x, y, milk_h if (x + y) % 4 == 0 else (milk_d if x > 8 else milk))
    c.save('item/chocolate_bucket.png')
    w('assets/%s/models/item/chocolate_bucket.json' % NS, {'parent': 'minecraft:item/generated', 'textures': {
        'layer0': 'minecraft:item/bucket', 'layer1': '%s:item/chocolate_bucket' % NS}})


# nutrients: a burlap pouch of orange meal, cord tied under the rolled-open mouth, sat upright and seen from a little above
def nutrients():
    s = Sprite([
        '................',
        '................',
        '......bbbbbb....',
        '.....bmmmmmmb...',
        '.....bbmmmmbb...',
        '......bbbbbb....',
        '.....tttttttt...',
        '....bbbbbbbbb...',
        '...bbbbbbbbbbb..',
        '..bbbbbbbbbbbbb.',
        '..bbbbbbbbbbbbb.',
        '..bbbbbbbbbbbbb.',
        '..bbbbbbbbbbbb..',
        '...bbbbbbbbbbb..',
        '....bbbbbbbb....',
        '................',
    ], {'b': 'burlap', 'm': 'meal', 't': 'leather'}, grain=SOFT, seed=7)
    for x, y in ((7, 3), (9, 4)):
        s.detail(x, y, kit_tone('meal', 5))
    for x, y in ((6, 8), (9, 8), (5, 10), (8, 11)):             # folds gathered under the cord
        s.detail(x, y, kit_tone('burlap', 2))
    s.save(item_png('nutrients'))


# planar keystone: the wedge stone that locks an arch, cut from pale rock and stood on its narrow end, three-quarter with the
# top and right faces showing; a ring carved in the front. Neutral greys only: GateClient multiplies layer0 by the plane colour.
def planar_keystone():
    s = Sprite([
        '................',
        '................',
        '....tttttttttt..',
        '...ttttttttttrr.',
        '..tttttttttttrr.',
        '.ssssssssssssrr.',
        '.ssssssssssssrr.',
        '..sssssssssssrr.',
        '..ssssssssssrrr.',
        '..ssssssssssrr..',
        '...sssssssssrr..',
        '...ssssssssrrr..',
        '...ssssssssrr...',
        '....sssssssr....',
        '................',
        '................',
    ], {'t': 'tint_light', 's': 'tint_mid', 'r': 'tint_dark'}, grain=SOFT, seed=9, shiny='')
    for x, y in ((6, 7), (7, 7), (8, 7), (5, 8), (9, 8), (5, 9), (9, 9), (5, 10), (9, 10), (6, 11), (7, 11), (8, 11)):
        s.detail(x, y, kit_tone('tint_mid', 1))
    for x, y in ((6, 8), (7, 8), (10, 9), (10, 10)):            # the lit lip of the carving
        s.detail(x, y, kit_tone('tint_mid', 4))
    s.save(item_png('planar_keystone'))


# diamondflesh (infusion icons): a cut lump of flesh crusted over with diamond from its upper side, lying three-quarter
def diamondflesh():
    s = Sprite([
        '................',
        '................',
        '......dd........',
        '.....dddd..d....',
        '...dddddddddd...',
        '..ddddddddddff..',
        '..dddddddddfff..',
        '.dddddddddffff..',
        '.ddddddddfffff..',
        '.fddddddffffff..',
        '.ffdddffffffff..',
        '..fffffffffff...',
        '...fffffffff....',
        '.....fffff......',
        '................',
        '................',
    ], {'d': 'diamond', 'f': 'flesh'}, grain=SOFT, seed=21)
    for x, y in ((5, 5), (6, 6), (7, 7), (8, 5), (4, 8), (9, 6)):   # facet edges across the crust
        s.detail(x, y, kit_tone('diamond', 1))
    for x, y in ((6, 5), (4, 7), (8, 4)):
        s.detail(x, y, kit_tone('diamond', 5))
    for x, y in ((11, 9), (9, 11)):                              # marbling in the meat
        s.detail(x, y, kit_tone('flesh', 4))
    s.save(item_png('infusion_diamondflesh'))
    s.save(item_png('self_diamondflesh'))


# node monitor (item icon of the block): a small iron instrument case on brass feet, three-quarter from above, a dark glass
# screen in its face with one live trace
def node_monitor():
    s = Sprite([
        '................',
        '................',
        '...tttttttttttt.',
        '..ttttttttttttr.',
        '.iiiiiiiiiiiirr.',
        '.iggggggggggirr.',
        '.iggggggggggirr.',
        '.iggggggggggirr.',
        '.iggggggggggirr.',
        '.iggggggggggirr.',
        '.iggggggggggirr.',
        '.iiiiiiiiiiiirr.',
        '.iiiiiiiiiiiir..',
        '..bb......bb....',
        '................',
        '................',
    ], {'i': 'iron', 't': 'iron', 'r': 'iron', 'g': 'screen', 'b': 'brass'}, grain=SOFT, seed=13, flat='g', shiny='')
    for x, y in ((3, 8), (4, 8), (5, 7), (6, 6), (7, 8), (8, 9), (9, 8), (10, 8)):   # the trace
        s.detail(x, y, kit_tone('screen_glow', 4 if x in (6, 8) else 3))
    s.detail(2, 3, kit_tone('iron', 5))
    s.save(item_png('node_monitor'))


# ---------------------------------------------------------------- mercurial slime skin: silver quicksilver with a blue sheen (the slime model's UV layout)
def face_cube(c, u, v, wd, ht, dp, fn):
    """Paint a model cube's six faces; fn(face, x, y, fw, fh) -> colour."""
    layout = {
        'top': (u + dp, v, wd, dp), 'bottom': (u + dp + wd, v, wd, dp),
        'right': (u, v + dp, dp, ht), 'front': (u + dp, v + dp, wd, ht),
        'left': (u + dp + wd, v + dp, dp, ht), 'back': (u + 2 * dp + wd, v + dp, wd, ht),
    }
    for face, (fx, fy, fw, fh) in layout.items():
        for y in range(fh):
            for x in range(fw):
                c.set(fx + x, fy + y, fn(face, x, y, fw, fh))


def mercurial_slime():
    c = Canvas(64, 32)
    outer_base, outer_hi, outer_lo = hx('b8c6d6', 205), hx('e8f0f8', 205), hx('7f93ab', 205)

    def outer(face, x, y, fw, fh):
        n = noise(x + {'top': 0, 'bottom': 9, 'right': 17, 'front': 23, 'left': 31, 'back': 41}[face], y, 7)
        wave = 0.5 + 0.5 * ((x * 2 + y * 3 + (3 if face == 'back' else 0)) % 7) / 6.0
        v = 0.65 * wave + 0.35 * n
        if face == 'top':
            v += 0.12
        if face == 'bottom':
            v -= 0.18
        if v > 0.72:
            return outer_hi
        if v < 0.38:
            return outer_lo
        return outer_base
    face_cube(c, 0, 0, 8, 8, 8, outer)
    inner_a, inner_b = hx('59708c'), hx('3b4f6a')

    def inner(face, x, y, fw, fh):
        return inner_a if noise(x, y, {'top': 1, 'bottom': 2, 'right': 3, 'front': 4, 'left': 5, 'back': 6}[face]) > 0.45 else inner_b
    face_cube(c, 0, 16, 6, 6, 6, inner)

    def eye(face, x, y, fw, fh):
        return hx('0e1624') if (x + y) % 2 == 0 else hx('1c2a40')
    face_cube(c, 32, 0, 2, 2, 2, eye)
    face_cube(c, 32, 4, 2, 2, 2, eye)
    face_cube(c, 32, 8, 1, 1, 1, lambda f, x, y, fw, fh: hx('0e1624'))
    c.save('entity/mercurial_slime.png')


if __name__ == '__main__':
    animated_golem(); golem_powder(); phial_liquid(True); phial_liquid(False); chocolate_bar(); chocolate_bucket(); nutrients()
    planar_keystone(); diamondflesh(); node_monitor(); mercurial_slime()
    print('horizons redrawn art written')

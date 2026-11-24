"""Our own redraws of the textures that used to be copied from the 1.7.10 originals and were Thaumcraft-4-derived art
(asset cleanup, 2026-11-24): drawn here from scratch with new silhouettes, kept at the old paths and sizes. Run from the
module root (via gen_all.py). Generators that used to copy these files no longer do."""
import sys, os
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *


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


# ---------------------------------------------------------------- animated golem icon: a little clay golem
def animated_golem():
    c = Canvas(16, 16)
    pal = {'o': hx('3b2a22'), 'a': hx('b5794a'), 'b': hx('d49a62'), 'c': hx('8c5733'), 'e': hx('ffe27a'), 'k': hx('5a3a28')}
    c.sprite([
        '................',
        '....oooooooo....',
        '...obbbbbbbbo...',
        '...obeebbeebo...',
        '...obaaaaaaao...',
        '....oacccccao...'[:16],
        '.ooooooooooooo..'[:16],
        '.obbbaaaaaabbbo.',
        '.oabaaccccaaabo.',
        '.ooaoaaaaaaoaoo.',
        '..oaoaaccaaoao..',
        '..oooaaccaaooo..',
        '....oaaooaao....',
        '....okkookko....',
        '...oooooooooo...',
        '................',
    ], pal)
    c.save('item/animated_golem.png')


# ---------------------------------------------------------------- golem powder: a heap of amber dust with twinkles, 8 frames
def golem_powder():
    heap = [
        '................',
        '................',
        '................',
        '................',
        '................',
        '................',
        '................',
        '......oo........',
        '.....oaao.......',
        '....oabbao.o....',
        '..ooabbbbaaoo...',
        '.oaabbbhbbbaao..',
        '.oacaabbbbaacao.',
        '..ocaaaaaaaaco..',
        '...oooooooooo...',
        '................',
    ]
    pal = {'o': hx('5e3a14'), 'a': hx('c28a2a'), 'b': hx('e3b448'), 'h': hx('fff0a8'), 'c': hx('94621c')}
    twinkles = [(5, 6), (9, 3), (12, 7), (3, 10), (13, 4), (7, 12), (4, 8), (11, 9)]
    c = Canvas(16, 16 * 8)
    for f in range(8):
        sub = Canvas(16, 16)
        sub.sprite(heap, pal)
        for k in range(3):
            tx, ty = twinkles[(f + k * 3) % 8]
            for dx, dy, col in ((0, 0, hx('ffffe0')), (1, 0, hx('ffe98a')), (-1, 0, hx('ffe98a')), (0, 1, hx('ffe98a')), (0, -1, hx('ffe98a'))):
                if k == 0 or (dx, dy) == (0, 0):
                    sub.set(tx + dx, ty + dy, col)
        for y in range(16):
            for x in range(16):
                c.px[(f * 16 + y) * 16 + x] = sub.get(x, y)
    c.save('item/golem_powder.png')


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


# ---------------------------------------------------------------- chocolate bar: a foil-wrapped bar of squares
def chocolate_bar():
    c = Canvas(16, 16)
    spans = [(y, 1, 14) for y in range(5, 12)]
    choc, choc_d, choc_h, foil, foil_d = hx('5b3320'), hx('3a1f12'), hx('83502f'), hx('cfd2d8'), hx('9aa0ac')

    def shade(x, y, i):
        if x <= 4:
            return foil_d if (x + y) % 3 == 0 else foil
        gx, gy = (x - 5) % 3, (y - 5) % 3
        if gx == 2 or gy == 2:
            return choc_d
        if gx == 0 and gy == 0:
            return choc_h
        return choc
    c.fill_spans(spans, shade, hx('24140c'))
    c.save('item/chocolate_bar.png')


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


# ---------------------------------------------------------------- nutrients: a tied cloth pouch of orange meal
def nutrients():
    c = Canvas(16, 16)
    cloth, cloth_d, cloth_h, meal = hx('b48c56'), hx('84623a'), hx('d4ae78'), hx('d4622a')
    spans = [(5, 6, 9), (6, 5, 10), (7, 4, 11), (8, 3, 12), (9, 3, 12), (10, 3, 12), (11, 4, 11), (12, 5, 10), (13, 6, 9)]

    def shade(x, y, i):
        if y == 7 or (y == 8 and 4 <= x <= 11):
            return meal if noise(x, y, 3) > 0.35 else tone(meal, 1.2)
        if x <= 5:
            return cloth_h
        if x >= 10:
            return cloth_d
        return cloth
    c.fill_spans(spans, shade, hx('432b17'))
    for x, y in ((6, 3), (7, 2), (8, 2), (9, 3), (7, 4), (8, 4)):
        c.set(x, y, hx('432b17') if (x, y) in ((6, 3), (9, 3), (7, 2), (8, 2)) else cloth)
    c.set(7, 3, cloth_d); c.set(8, 3, cloth_d)
    c.save('item/nutrients.png')


# ---------------------------------------------------------------- planar keystone: a round stone disc in light grey (tinted by its plane), a carved mark at the centre
def planar_keystone():
    c = Canvas(16, 16)
    spans = centred([(1, 6), (2, 10), (3, 12), (4, 14), (5, 14), (6, 14), (7, 14), (8, 14), (9, 14), (10, 14), (11, 14), (12, 12), (13, 10), (14, 6)])

    def shade(x, y, i):
        d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
        n = noise(x, y, 4)
        if d > 5.6:
            return hx('b4b4b4') if x + y > 15 else hx('d8d8d8')
        base = hx('e6e6e6') if n > 0.3 else hx('d2d2d2')
        return base
    c.fill_spans(spans, shade, hx('4a4a4a'))
    mark = hx('5c5c5c')
    for y in range(4, 12):
        for x in (7, 8):
            c.set(x, y, mark)
    for x in range(4, 12):
        for y in (7, 8):
            c.set(x, y, mark)
    for x, y in ((6, 6), (9, 6), (6, 9), (9, 9)):
        c.set(x, y, hx('8a8a8a'))
    c.save('item/planar_keystone.png')


# ---------------------------------------------------------------- diamond flesh icons: a lump of crystalline blue flesh
def diamondflesh():
    c = Canvas(16, 16)
    spans = [(3, 6, 10), (4, 4, 12), (5, 3, 13), (6, 2, 13), (7, 2, 14), (8, 2, 13), (9, 3, 13), (10, 3, 12), (11, 4, 11), (12, 5, 10)]
    tones = [hx('2a8fb8'), hx('3cb0d8'), hx('5cc8e8'), hx('1f6f94'), hx('7edcf0')]

    def shade(x, y, i):
        cell = int(noise(x // 3 + (y // 2) * 5, y // 2, 21) * len(tones))
        col = tones[cell]
        if (x * 5 + y * 3) % 11 == 0:
            col = hx('d8f6ff')
        return col
    c.fill_spans(spans, shade, hx('0d3a55'))
    c.save('item/infusion_diamondflesh.png')
    c.save('item/self_diamondflesh.png')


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
    planar_keystone(); diamondflesh(); mercurial_slime()
    print('horizons redrawn art written')

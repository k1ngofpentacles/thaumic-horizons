"""H7-5: the voidling's skin, painted for OUR powder golem model (PowderGolemRenderer: six boxes, head 4.4, torso 6x5x3.6, arms 2.2x5x2.2,
legs 2.6x5x2.6 sixteenths) in its own UV layout: a 64x72 sheet, two texels per sixteenth, each part a vanilla-style cuboid unwrap.
Colours and details are taken from the original Horizons golem_void.png (LGPL, Kentington, credited in CREDITS.md): the base metal and its
horizontal banding from the sheet's metal strip, the rivet colour from its warm pixels, the eye colour from the face. Nothing is copied
pixel for pixel. Parts, in the renderer's draw order (PowderGolemRenderer.PARTS must match): (u, v, w, h, d) in texels.
Run from the module root via gen_all.py (after gen_h7_craft.py). The original is read from reference/unpacked."""
import os, random, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

SRC = '../../reference/unpacked/ThaumicHorizons-1.9.0/assets/thaumichorizons/textures/models/golem_void.png'
W, H = 64, 72
PARTS = [(0, 50, 5, 10, 5), (20, 50, 5, 10, 5), (0, 18, 12, 10, 7), (0, 36, 4, 10, 4), (16, 36, 4, 10, 4), (0, 0, 9, 9, 9)]


def palette():
    with open(SRC, 'rb') as f:
        w, h, px = read_png(f.read())
    strip = [px[y * w + x] for y in range(40, 51) for x in range(12, 44) if px[y * w + x][3] > 0]
    base = tuple(sum(p[i] for p in strip) // len(strip) for i in range(3))
    warm = max(strip, key=lambda p: p[0] - p[2])
    face = [px[y * w + x] for y in range(52, 63) for x in range(14, 25)]
    eye = max(face, key=lambda p: p[1] - p[0])
    return base, warm[:3], eye[:3]


def lift(c, k):
    return tuple(max(0, min(255, int(v * k))) for v in c)


def main():
    base, warm, eye = palette()
    base = lift(base, 1.0 if sum(base) > 120 else 1.6)   # the original sheet is nearly black; keep its hue, make it readable
    warm = lift(warm, 1.4)
    eye = None   # no eyes: the face is a void
    print('base', base, 'rivet', warm)
    rnd = random.Random(75)
    px = [(0, 0, 0, 0)] * (W * H)

    def put(x, y, c):
        if 0 <= x < W and 0 <= y < H:
            px[y * W + x] = c + (255,)

    def face(x0, y0, w, h, front=False, back=False, head=False):
        for y in range(h):
            band = 1.12 if (y % 4) < 2 else 0.9    # the original's horizontal banding
            for x in range(w):
                f = band * (1.0 + (rnd.random() - 0.5) * 0.14)
                if x in (0, w - 1) or y in (0, h - 1):
                    f *= 0.6
                put(x0 + x, y0 + y, lift(base, f))
        if (front or back) and w >= 4 and h >= 4 and not head:
            for x, y in ((1, 1), (w - 2, 1), (1, h - 2), (w - 2, h - 2)):
                put(x0 + x, y0 + y, warm)
        if front and head:
            # a void for a face, no eyes (the original head front is one solid black rectangle: a one pixel border of metal at the sides and
            # top, black down to the bottom edge)
            for y in range(1, h):
                for x in range(1, w - 1):
                    put(x0 + x, y0 + y, (0, 0, 0))

    for i, (u, v, w, h, d) in enumerate(PARTS):
        head = i == 5
        face(u + d, v, w, d)                              # top
        face(u + d + w, v, w, d)                          # bottom
        face(u, v + d, d, h)                              # right
        face(u + d, v + d, w, h, front=True, head=head)   # front
        face(u + d + w, v + d, d, h)                      # left
        face(u + d + w + d, v + d, w, h, back=True)       # back
    write_png(os.path.join(A, 'textures', 'entity', 'golem_void.png'), W, H, px)
    print('H7-5 voidling skin done')


main()

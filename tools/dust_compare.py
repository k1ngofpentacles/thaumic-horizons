"""Comparison sheet for the Dust look: original | old tan | middle candidate | final. Each column: one tile at 8x, then a 3x3 field at 4x.
Usage: python -I tools/dust_compare.py <old_tan.png> <out.png>   (run from the module root; the final is the shipped dust.png)"""
import os, sys
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
sys.path.insert(0, os.path.join(HERE, '..', '..', '..', 'tools', 'art-style'))
from pngio import read_png, write_png
from dust_look import ORIGINAL_DUST, dust_mid

def load(p):
    with open(p, 'rb') as f:
        return read_png(f.read())[2]

def scaled(px, s, reps=1):
    n = 16 * reps
    return [px[((y // s) % 16) * 16 + ((x // s) % 16)] for y in range(n * s) for x in range(n * s)], n * s

tiles = [load(ORIGINAL_DUST), load(sys.argv[1]), dust_mid(), load(os.path.join(HERE, '..', 'src', 'main', 'resources',
         'assets', 'thaumichorizons', 'textures', 'block', 'dust.png'))]
pad = 8; bg = (30, 30, 34, 255)
w1 = 16 * 8; w2 = 48 * 4
colw = max(w1, w2)
W = pad + 4 * (colw + pad); H = pad + w1 + pad + w2 + pad
canvas = [bg] * (W * H)
for i, t in enumerate(tiles):
    x0 = pad + i * (colw + pad)
    for (px, size), y0 in ((scaled(t, 8), pad), (scaled(t, 4, 3), pad + w1 + pad)):
        for y in range(size):
            for x in range(size):
                canvas[(y0 + y) * W + x0 + x] = px[y * size + x]
write_png(sys.argv[2], W, H, canvas)
print('wrote', sys.argv[2], W, H)

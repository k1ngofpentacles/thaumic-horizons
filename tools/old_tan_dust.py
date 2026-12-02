"""Rebuilds the 0.6.0 tan Dust tile (the old gen_h7_plane.dust_texture, kept here for the comparison sheet only)."""
import os, random, sys
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', '..', 'tools', 'art-style'))
from pngio import write_png

def old_tan():
    rnd = random.Random(7)
    px = []
    for y in range(16):
        for x in range(16):
            f = 0.82 + rnd.random() * 0.3 + (0.08 if (x + y * 3) % 7 == 0 else 0.0)
            px.append(tuple(max(0, min(255, int(c * f))) for c in (196, 178, 150)) + (255,))
    return px

if __name__ == '__main__':
    write_png(sys.argv[1], 16, 16, old_tan())

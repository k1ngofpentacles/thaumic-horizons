"""Dust block, the 'mid' look: a candidate between our tan redraw (0.6.0) and the original's dark grey. NOT shipped
until the user picks it: gen_h7_plane.py writes block/dust.png from it only when its DUST_LOOK is 'mid'.

What it is: fine dust heaped in bulk (lint, ash, skin, soil and mineral fines mixed). In a heap that reads as a warm
grey ("greige"): mid value, about a tenth saturation, hue in the orange-yellow 30s, a very even surface with a few
pale mineral grains and a few dark fibres or soot specks. Not sand (ours: lighter, a quarter saturation) and not
soot (the original: neutral, value 0.28).

Pattern, from the original's measured habits (statistics only, no pixels taken): one grain per pixel on a 16x16 tile,
values bell-shaped and narrow around the base, about 3% bright and 3% dark single-pixel specks, no larger shapes, so
the tile repeats without a seam.

Run alone to write the candidate somewhere else:  python -I tools/dust_look.py <out.png>
"""
import os, random, sys
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', '..', 'tools', 'art-style'))
from artkit import ramp

# Bulk dust: base 7d776f (hue 34, saturation 0.11, L* 50: halfway in lightness between the original's 464646, L* 30,
# and our bfad92, L* 71). A soft ramp: darker grains turn cool (soot), lighter ones warm (mineral fines).
# If this look is picked, move the ramp to artkit.MATERIALS as 'bulk_dust'.
BULK_DUST = ramp('7d776f', shift=6, spread=0.45)


def _mix(a, b, t):
    return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3)) + (255,)


def dust_mid():
    rnd = random.Random(7)
    shadow, base, light = BULK_DUST[2], BULK_DUST[3], BULK_DUST[4]
    px = []
    for _ in range(256):
        g = max(-1.0, min(1.0, rnd.gauss(0.0, 0.4)))            # narrow bell, as the original's
        c = _mix(base, light, g) if g >= 0 else _mix(base, shadow, -g)
        k = rnd.random()
        if k < 0.03:
            c = _mix(light, BULK_DUST[5], 0.45)                   # a pale mineral grain
        elif k < 0.06:
            c = _mix(shadow, BULK_DUST[1], 0.6)                   # a dark fibre or soot speck
        px.append(c)
    return px


# 'original_ours': the original's pixel layout and value structure (read at generation time from the reference jar
# sources, LGPL, Kentington) in our tan colours. Each pixel's lightness relative to the original's mean is scaled so the
# tile's relative standard deviation equals our 0.6.0 tan's (0.087, the old f = 0.82 + 0.3*u spread), then applied as a
# multiplier to the tan mean colour, so hue stays tan and the mean stays #bfad92.
ORIGINAL_DUST = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', '..', 'reference', 'src',
                             'ThaumicHorizons-1.9.0', 'assets', 'thaumichorizons', 'textures', 'blocks', 'dust.png')
TAN_MEAN = (0xbf, 0xad, 0x92)
TAN_REL_STD = 0.087


def _original_lightness():
    from pngio import read_png
    with open(ORIGINAL_DUST, 'rb') as f:
        _, _, src = read_png(f.read())
    g = [(p[0] + p[1] + p[2]) / 3.0 for p in src]
    mean = sum(g) / len(g)
    rel = [(v - mean) / mean for v in g]
    std = (sum(r * r for r in rel) / len(rel)) ** 0.5
    return src, rel, std


def dust_original_ours():
    src, rel, std = _original_lightness()
    k = TAN_REL_STD / std
    out = []
    for r, p in zip(rel, src):
        m = 1.0 + r * k
        out.append(tuple(max(0, min(255, round(c * m))) for c in TAN_MEAN) + (p[3],))
    return out


def dust_original_mid():
    """'original_mid': the original's pixel layout and value structure on the middle candidate's ramp (BULK_DUST).
    Each pixel's lightness deviation from the original's mean is scaled so the tile's standard deviation equals the
    candidate's bell (0.4 of the ramp half-width, as dust_mid()), then picks the colour on the same ramp: base to
    light above the mean, base to shadow below. The darkest and lightest original pixels land at the ramp ends."""
    src, rel, std = _original_lightness()
    shadow, base, light = BULK_DUST[2], BULK_DUST[3], BULK_DUST[4]
    out = []
    for r, p in zip(rel, src):
        g = max(-1.0, min(1.0, r * 0.4 / std))
        out.append((_mix(base, light, g) if g >= 0 else _mix(base, shadow, -g))[:3] + (p[3],))
    return out


if __name__ == '__main__':
    from pngio import write_png
    write_png(sys.argv[1], 16, 16, dust_mid())
    print('wrote', sys.argv[1])

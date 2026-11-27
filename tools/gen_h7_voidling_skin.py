"""H7-5 / UT-3: the voidling's skin (black eyes, no eyes layer), for Thaumaturge's golem rig (CopperGolemRig, 64x64 sheet).
Look settled by the chief on the user's word (black eyes on the host face): the host's own `entity/golem/copper_golem.png` (used with the Thaumaturge
author's permission) are read from the host jar in the live pack (never committed) and recoloured, pixel for pixel, to the voidling's palette
with a luminance ramp: the host's shading, layout and alpha are kept. The palette (base metal) is still taken from the
original Horizons golem_void.png (LGPL, Kentington, credited in CREDITS.md), as before. The output ships altered host pixels (CREDITS.md).
Run from the module root via gen_all.py (after gen_h7_craft.py). Without the host jar it prints a message and leaves the files as they are."""
import os, sys, zipfile
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

SRC = '../../reference/unpacked/ThaumicHorizons-1.9.0/assets/thaumichorizons/textures/models/golem_void.png'
HOST_JARS = [
    os.path.expandvars(r'%APPDATA%\PrismLauncher\instances\moving castle pack\minecraft\mods\thaumaturge-1.21.1-NeoForge-1.1.1.jar'),
    os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'libs', 'thaumaturge-1.21.1-NeoForge-1.1.1.jar'),
]
HOST_SKIN = 'assets/thaumaturge/textures/entity/golem/copper_golem.png'
HOST_EYES = 'assets/thaumaturge/textures/entity/golem/copper_golem_eyes.png'


def read_indexed(data):
    """Decodes an 8-bit-or-less palette PNG (the host's golem sheets are 4 and 2 bit) or, otherwise, defers to genlib.read_png."""
    import struct, zlib
    pos, idat, pal, trns = 8, b'', b'', b''
    while pos < len(data):
        n, = struct.unpack('>I', data[pos:pos + 4]); t = data[pos + 4:pos + 8]; d = data[pos + 8:pos + 8 + n]; pos += 12 + n
        if t == b'IHDR': wid, hei, bd, ct, _, _, il = struct.unpack('>IIBBBBB', d)
        elif t == b'PLTE': pal = d
        elif t == b'tRNS': trns = d
        elif t == b'IDAT': idat += d
    if ct != 3 or bd == 8 or il:
        return read_png(data)
    raw = zlib.decompress(idat); stride = (wid * bd + 7) // 8; prev = bytearray(stride); p = 0; px = []
    for y in range(hei):
        f = raw[p]; line = bytearray(raw[p + 1:p + 1 + stride]); p += 1 + stride
        for i in range(stride):
            a = line[i - 1] if i >= 1 else 0; b = prev[i]; c = prev[i - 1] if i >= 1 else 0
            if f == 1: line[i] = (line[i] + a) & 255
            elif f == 2: line[i] = (line[i] + b) & 255
            elif f == 3: line[i] = (line[i] + (a + b) // 2) & 255
            elif f == 4:
                pa = abs(b - c); pb = abs(a - c); pc = abs(a + b - 2 * c)
                line[i] = (line[i] + (a if pa <= pb and pa <= pc else (b if pb <= pc else c))) & 255
        prev = line
        for x in range(wid):
            bit = x * bd
            idx = (line[bit // 8] >> (8 - bd - bit % 8)) & ((1 << bd) - 1)
            px.append((pal[idx * 3], pal[idx * 3 + 1], pal[idx * 3 + 2], trns[idx] if idx < len(trns) else 255))
    return wid, hei, px


def palette():
    with open(SRC, 'rb') as f:
        w, h, px = read_png(f.read())
    strip = [px[y * w + x] for y in range(40, 51) for x in range(12, 44) if px[y * w + x][3] > 0]
    base = tuple(sum(p[i] for p in strip) // len(strip) for i in range(3))
    # the second value is unused since the eyes layer was dropped (the eyes are painted black)
    warm = max(strip, key=lambda p: p[0] - p[2])
    return base, lift(warm[:3], 230.0 / max(warm[:3]))


def lift(c, k):
    return tuple(max(0, min(255, int(v * k))) for v in c)


def lerp(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))


def recolour(px, dark, mid, light):
    out = []
    for r, g, b, a in px:
        if a == 0:
            out.append((0, 0, 0, 0))
            continue
        lum = (0.299 * r + 0.587 * g + 0.114 * b) / 255.0
        c = lerp(dark, mid, lum / 0.5) if lum < 0.5 else lerp(mid, light, (lum - 0.5) / 0.5)
        out.append(c + (a,))
    return out


def main():
    jar = next((p for p in HOST_JARS if os.path.exists(p)), None)
    if jar is None:
        print('host Thaumaturge jar not found, voidling skin not refreshed')
        return
    base, eye = palette()
    base = lift(base, 1.0 if sum(base) > 120 else 1.6)   # the original sheet is nearly black; keep its hue, make it readable
    print('base', base, 'eye', eye)
    with zipfile.ZipFile(jar) as z:
        sw, sh, skin = read_indexed(z.read(HOST_SKIN))
    skin_out = recolour(skin, lift(base, 0.4), base, lift(base, 2.4))
    # The eyes (user, 2026-11-27: "Just make the voidlings eyes black"): every pixel the host lights in its eyes layer
    # (copper_golem_eyes.png, same sheet layout) is painted black on the skin; no glowing layer is drawn.
    with zipfile.ZipFile(jar) as z:
        ew, eh, eyes = read_indexed(z.read(HOST_EYES))
    assert (ew, eh) == (sw, sh), 'the host eyes sheet no longer matches the skin sheet'
    n = 0
    for i, e in enumerate(eyes):
        if e[3] > 0:
            skin_out[i] = (6, 5, 9, 255); n += 1
    print('eye pixels painted black:', n)
    write_png(os.path.join(A, 'textures', 'entity', 'golem_void.png'), sw, sh, skin_out)
    print('voidling skin done (host copper golem recoloured, eyes black, no eyes layer)')


main()

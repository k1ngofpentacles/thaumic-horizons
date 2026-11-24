"""H7-1: the planar rift core. Research entries at the original cells (Planar Theory, Transduction Amplifier, Vortex Attenuation, New
Horizons), the arcane recipes (Planar Conduit, Transduction Amplifier), the Vortex Attenuator infusion, models, blockstates, loot, sounds.json
and all art (drawn here; nothing Thaumcraft-derived). The hum itself is made by tools/gen_h7_sound.py (needs numpy and soundfile, so it is
not part of gen_all.py; its ogg is committed). Run from the module root via gen_all.py (after gen_h6_machines.py). Lang: lang_h7_rift.py.

TC4 -> Thaumaturge: AURA auram, ENERGY potentia, VOID vacuos, MAGIC praecantatio, ELDRITCH alienis, HUNGER desiderium, TRAP vinculum,
AIR aer, FIRE ignis, ORDER ordo; Void metal Ingot ingot_void; wisp essence (any) -> tag c:wisp_essences (gen_h7_wisp.py); Nitor -> the nitors tag;
Node Stabilizer / Node Transducer / Amber / Thaumium ingot by their Thaumaturge ids; the Planar Conduit is ours.
Parents: VISPOWER -> vis_relay (H6 precedent), VOIDMETAL -> essentia_smelter_void (the smelter that makes the void ingot)."""
import math, os, random, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

VP = f'~{T}:vis_relay'
VM = f'~{T}:essentia_smelter_void'
CONDUIT = {'item': f'{NS}:planar_conduit'}

# ---------------------------------------------------------------- research (original cells; all concealed -> hidden)
entry('planar_theory', 10, 8, f'{NS}:planar_conduit', [f'{T}:infusion', VP, VM], [('vacuos', 5), ('praecantatio', 5), ('alienis', 5)],
      [f'{NS}:arcane_workbench/planar_conduit'], meta=['hidden'], complexity=3)
entry('transduction_amplifier', 12, 6, f'{NS}:transduction_amplifier', [f'{NS}:planar_theory'], [('auram', 4), ('potentia', 4), ('vacuos', 3)],
      [f'{NS}:arcane_workbench/transduction_amplifier'], meta=['hidden'], complexity=3)
entry('vortex_stabilizer', 12, 10, f'{NS}:vortex_attenuator', [f'{NS}:planar_theory'], [('auram', 3), ('desiderium', 3), ('vinculum', 3)],
      [f'{NS}:infusion/vortex_attenuator'], meta=['hidden'], complexity=2)
entry('planar_rift', 14, 8, f'{NS}:planar_vortex', [f'{NS}:vortex_stabilizer', f'{NS}:transduction_amplifier'],
      [('vacuos', 4), ('praecantatio', 4), ('alienis', 2)], [], warp=3, meta=['hidden', 'spiky'], complexity=2)

# ---------------------------------------------------------------- recipes
arcane_shaped('planar_conduit', 'planar_theory', ['VEV', 'EPE', 'VEV'],
              {'V': it('ingot_void'), 'E': {'tag': 'c:wisp_essences'}, 'P': it('minecraft:ender_pearl')},
              [(p, 50) for p in PRIMALS], 'planar_conduit')
arcane_shaped('transduction_amplifier', 'transduction_amplifier', [' C ', 'ATA', 'RNR'],
              {'C': CONDUIT, 'A': it('amber'), 'T': it('node_transducer'), 'R': it('minecraft:redstone_block'), 'N': {'tag': f'{T}:nitors'}},
              [('aer', 10), ('ignis', 10), ('ordo', 10)], 'transduction_amplifier')
infusion('vortex_attenuator', 'vortex_stabilizer', [('auram', 8), ('vinculum', 32), ('desiderium', 32), ('potentia', 16)], it('node_stabilizer'),
         [CONDUIT, it('ingot_thaumium'), it('amber'), it('ingot_thaumium')], 6, 'vortex_attenuator')

add_item_aspects('planar_conduit', [('vacuos', 12), ('praecantatio', 8), ('alienis', 8), ('permutatio', 4)])
add_item_aspects('transduction_amplifier', [('potentia', 8), ('vacuos', 4), ('machina', 4), ('auram', 4)])
add_item_aspects('vortex_attenuator', [('vinculum', 8), ('desiderium', 8), ('potentia', 4), ('auram', 4)])
add_item_aspects('planar_vortex', [('vacuos', 32), ('desiderium', 16), ('alienis', 16), ('potentia', 8)])
add_item_aspects('planar_vortex_creative', [('vacuos', 32), ('desiderium', 16), ('alienis', 16), ('potentia', 8)])

# ---------------------------------------------------------------- models, blockstates, loot, sounds
FACINGS = {'north': {}, 'east': {'y': 90}, 'south': {'y': 180}, 'west': {'y': 270}, 'up': {'x': 270}, 'down': {'x': 90}}

def oriented(name):
    """Observer-style blockstate: the model's north face is the front; powered switches to the _on model."""
    for suffix, on in (('', False), ('_on', True)):
        w(f'assets/{NS}/models/block/{name}{suffix}.json', {'parent': 'minecraft:block/orientable', 'textures': {
            'front': f'{NS}:block/{name}_front{suffix}', 'side': f'{NS}:block/{name}_side', 'top': f'{NS}:block/{name}_side'}})
    w(f'assets/{NS}/blockstates/{name}.json', {'variants': {
        f'facing={f},powered={"true" if on else "false"}': {'model': f'{NS}:block/{name}{"_on" if on else ""}', **rot}
        for f, rot in FACINGS.items() for on in (False, True)}})
    w(f'assets/{NS}/models/item/{name}.json', {'parent': f'{NS}:block/{name}'})
    drop_self_loot(name)

oriented('transduction_amplifier')
oriented('vortex_attenuator')
gen('planar_conduit')
for name in ('planar_vortex', 'planar_vortex_creative'):
    gen(name)
    w(f'assets/{NS}/models/block/{name}.json', {'textures': {'particle': f'{NS}:item/{name}'}})
    block_state_simple(name)
w(f'assets/{NS}/sounds.json', {'planar_vortex_hum': {'sounds': [f'{NS}:planar_vortex_hum'], 'subtitle': f'subtitles.{NS}.planar_vortex_hum'}})

# ---------------------------------------------------------------- art (all drawn here)
def canvas(wid, hei):
    return [(0, 0, 0, 0)] * (wid * hei)

def put(px, wid, x, y, c):
    if 0 <= x < wid and 0 <= y < len(px) // wid:
        px[y * wid + x] = c

def shade(c, f):
    return (max(0, min(255, int(c[0] * f))), max(0, min(255, int(c[1] * f))), max(0, min(255, int(c[2] * f))), c[3] if len(c) > 3 else 255)

def rect(px, wid, x0, y0, x1, y1, c):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            put(px, wid, x, y, c)

def save(path, wid, hei, px):
    write_png(os.path.join(A, 'textures', path), wid, hei, px)

def metal(base, seed, rivets=True):
    """16x16 plate: noisy metal with a lighter top-left rim and rivets."""
    rnd = random.Random(seed)
    px = []
    for y in range(16):
        for x in range(16):
            f = 1.0 + (rnd.random() - 0.5) * 0.18
            if x in (0, 15) or y in (0, 15):
                f *= 0.72
            elif x == 1 or y == 1:
                f *= 1.18
            px.append(shade(base + (255,), f))
    if rivets:
        for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
            put(px, 16, x, y, shade(base + (255,), 1.5))
    return px

def ring(px, cx, cy, r0, r1, c):
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - cx, y - cy)
            if r0 <= d <= r1:
                put(px, 16, x, y, c)

def disc(px, cx, cy, r, c):
    ring(px, cx, cy, 0, r, c)

BLUE = (70, 120, 200)
CYAN = (90, 200, 255)
COPPER = (150, 105, 70)
IRON = (96, 100, 112)

def amp_front(on):
    px = metal(COPPER, 11)
    coil = (255, 200, 90) if on else (110, 150, 220)
    ring(px, 7.5, 7.5, 5.0, 6.5, shade(coil + (255,), 0.85))
    ring(px, 7.5, 7.5, 2.6, 3.8, shade(coil + (255,), 1.0))
    disc(px, 7.5, 7.5, 1.6, (255, 250, 220, 255) if on else (30, 40, 70, 255))
    return px

def amp_side():
    px = metal(COPPER, 12)
    for y in (5, 6, 9, 10):
        rect(px, 16, 2, y, 13, y, shade(BLUE + (255,), 0.9))
    return px

def att_front(on):
    px = metal(IRON, 21)
    disc(px, 7.5, 7.5, 5.2, (30, 36, 50, 255))
    glow = (0, 128, 255) if on else (40, 70, 120)
    ring(px, 7.5, 7.5, 3.2, 4.6, glow + (255,))
    disc(px, 7.5, 7.5, 2.0, (200, 235, 255, 255) if on else (20, 28, 48, 255))
    return px

def att_side():
    px = metal(IRON, 22)
    rect(px, 16, 3, 7, 12, 8, (0, 100, 200, 255))
    return px

save('block/transduction_amplifier_front.png', 16, 16, amp_front(False))
save('block/transduction_amplifier_front_on.png', 16, 16, amp_front(True))
save('block/transduction_amplifier_side.png', 16, 16, amp_side())
save('block/vortex_attenuator_front.png', 16, 16, att_front(False))
save('block/vortex_attenuator_front_on.png', 16, 16, att_front(True))
save('block/vortex_attenuator_side.png', 16, 16, att_side())

def conduit_icon():
    """A void-metal cage around a violet tesseract core."""
    px = canvas(16, 16)
    frame = (58, 52, 80, 255)
    hi = (120, 108, 160, 255)
    rect(px, 16, 3, 3, 12, 12, (24, 16, 40, 255))
    for t in (3, 12):
        rect(px, 16, 3, t, 12, t, frame)
        rect(px, 16, t, 3, t, 12, frame)
    rect(px, 16, 3, 3, 12, 3, hi)
    for i in range(0, 10):
        put(px, 16, 3 + i, 3 + i, shade(frame, 0.8))
        put(px, 16, 12 - i, 3 + i, shade(frame, 0.8))
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            if d < 3.4:
                put(px, 16, x, y, shade((170, 90, 255, 255), 1.3 - d / 3.4 * 0.6))
    put(px, 16, 7, 7, (255, 230, 255, 255))
    for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
        put(px, 16, x, y, (190, 170, 120, 255))
    return px

def vortex_icon(creative):
    px = canvas(16, 16)
    rim = (255, 215, 80) if creative else (200, 170, 255)
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            if d <= 3.6:
                put(px, 16, x, y, (10, 0, 22, 255))
            elif d <= 5.0:
                put(px, 16, x, y, shade(rim + (255,), 1.15 - (d - 3.6) * 0.45))
            elif d <= 7.5:
                a = int(210 * (1 - (d - 5.0) / 2.5) ** 1.5)
                ang = math.atan2(y - 7.5, x - 7.5)
                if math.sin(ang * 3 + d * 1.4) > -0.2 and a > 0:
                    put(px, 16, x, y, (rim[0] // 2, rim[1] // 2, 200, a))
    return px

save('item/planar_conduit.png', 16, 16, conduit_icon())
save('item/planar_vortex.png', 16, 16, vortex_icon(False))
save('item/planar_vortex_creative.png', 16, 16, vortex_icon(True))

def rift_texture(n=64):
    """The rift disc: a black core, a bright rim, three trailing spiral arms fading to a violet halo."""
    px = []
    c = (n - 1) / 2.0
    for y in range(n):
        for x in range(n):
            d = math.hypot(x - c, y - c) / c
            ang = math.atan2(y - c, x - c)
            if d >= 1.0:
                px.append((0, 0, 0, 0))
            elif d < 0.36:
                px.append((6, 0, 16, 255))
            elif d < 0.48:
                t = (d - 0.36) / 0.12
                px.append((int(230 - 60 * t), int(215 - 80 * t), 255, 255))
            else:
                t = (d - 0.48) / 0.52
                arm = 0.55 + 0.45 * math.sin(3 * ang + d * 9.0)
                a = int(235 * (1 - t) ** 1.6 * arm)
                px.append((140 + int(80 * (1 - t)), 100 + int(60 * (1 - t)), 255, max(0, a)))
    return px

save('misc/rift.png', 64, 64, rift_texture())
print('H7-1 rift data done')

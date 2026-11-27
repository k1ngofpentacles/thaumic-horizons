"""H5 cycle 2: the five arcane lenses, the Lens Case, the Evanescent block, the Greatwood and Thaumium boats. Writes research entries (original
cells), recipes, item/block models, tags and art (original LGPL art for the lens, case and boat icons and the ripple; the Lens Case GUI, the
lens wheel, the vortex and the evanescent texture are drawn here: the originals are TC4 or vanilla derived; the boat entities use
vanilla boat textures by reference, tinted in ArcaneBoatRenderer).
Run from the module root (via gen_all.py). Lang: lang_h5_lenses.py."""
import math, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

# ---------------------------------------------------------------- research (original cells; concealed -> hidden)
# Parents: GOGGLES -> unlock_artifice (the goggles recipe's research), INFUSION -> base_infusion, ARCANEEAR -> arcane_ear,
# FOCUSPOUCH -> focus_pouch, THAUMIUM -> metallurgy (the crucible research of the ingot).
entry('lens_fire', 2, -2, f'{NS}:lens_illumine', [f'{T}:unlock_artifice', f'{T}:base_infusion'],
      [('sensus', 3), ('lux', 3), ('potentia', 2)], [f'{NS}:infusion/lens_illumine'], complexity=2)
entry('lens_water', 1, -4, f'{NS}:lens_echo', [f'{NS}:lens_fire', f'~{T}:arcane_ear'],
      [('sensus', 4), ('permutatio', 2)], [f'{NS}:infusion/lens_echo'], meta=['hidden'], complexity=1)
entry('lens_earth', 3, -4, f'{NS}:lens_evanescent', [f'{NS}:lens_fire'],
      [('sensus', 4), ('vacuos', 2), ('lux', 2)], [f'{NS}:infusion/lens_evanescent'], meta=['hidden'], complexity=1)
entry('lens_air', -1, -4, f'{NS}:lens_kirlian', [f'{NS}:lens_fire'],
      [('sensus', 4), ('auram', 2), ('victus', 2), ('exanimis', 2)], [f'{NS}:infusion/lens_kirlian'], meta=['hidden'], complexity=1)
entry('lens_order_entropy', 5, -4, f'{NS}:lens_scholar', [f'{NS}:lens_fire'],
      [('sensus', 4), ('cognitio', 4), ('praecantatio', 2)], [f'{NS}:infusion/lens_scholar'], meta=['hidden'], complexity=1)
entry('lens_case', 2, -6, f'{NS}:lens_case', [f'{NS}:lens_air', f'{NS}:lens_water', f'{NS}:lens_earth', f'{NS}:lens_order_entropy', f'~{T}:focus_pouch'],
      [('vitreus', 2), ('fabrico', 4), ('vacuos', 2)], [f'{NS}:arcane_workbench/lens_case'], meta=['hidden'], complexity=1)
entry('greatwood_boat', 5, 8, f'{NS}:greatwood_boat', [f'{T}:base_infusion'],
      [('aqua', 1), ('motus', 1), ('fabrico', 1)], [f'{NS}:arcane_workbench/greatwood_boat'], complexity=1)
entry('thaumium_boat', 7, 8, f'{NS}:thaumium_boat', [f'{NS}:greatwood_boat', f'~{T}:metallurgy'],
      [('ignis', 2), ('metallum', 2), ('praecantatio', 2)], [f'{NS}:arcane_workbench/thaumium_boat'], complexity=1)

# ---------------------------------------------------------------- recipes (original infusions; shards are essentia crystals)
PANE = it('minecraft:glass_pane')
infusion('lens_illumine', 'lens_fire', [('lux', 20), ('potentia', 12), ('sensus', 20)], PANE,
         [it('minecraft:golden_carrot'), crystal('ignis'), it('minecraft:golden_carrot'), crystal('ignis')], 1, 'lens_illumine')
infusion('lens_echo', 'lens_water', [('sensus', 24), ('permutatio', 12), ('aqua', 12)], PANE,
         [it('arcane_ear'), crystal('aqua'), it('minecraft:note_block'), crystal('aqua')], 1, 'lens_echo')
infusion('lens_evanescent', 'lens_earth', [('sensus', 20), ('vacuos', 12), ('lux', 12)], PANE,
         [it('minecraft:glowstone_dust'), crystal('terra'), it('minecraft:ender_eye'), crystal('terra')], 1, 'lens_evanescent')
infusion('lens_kirlian', 'lens_air', [('sensus', 18), ('auram', 4), ('victus', 12), ('exanimis', 12)], PANE,
         [it('minecraft:bone'), crystal('aer'), it('minecraft:paper'), crystal('aer')], 1, 'lens_kirlian')
infusion('lens_scholar', 'lens_order_entropy', [('sensus', 24), ('cognitio', 12), ('praecantatio', 12)], PANE,
         [{'tag': f'{T}:scribing_tools'}, crystal('perditio'), it('minecraft:book'), crystal('ordo')], 1, 'lens_scholar')
# Lens Case: L leather, G iron ingot, B belt blank (the mundane girdle).
arcane_shaped('lens_case', 'lens_case', ['LGL', 'LBL', 'LLL'],
              {'L': {'tag': 'c:leathers'}, 'G': it('minecraft:iron_ingot'), 'B': it('girdle_mundane')},
              [('terra', 10), ('ordo', 10), ('perditio', 10)], 'lens_case')
GREATWOOD_LOGS = {'tag': f'{T}:greatwood_logs'}
arcane_shaped('greatwood_boat', 'greatwood_boat', ['G G', 'GGG'], {'G': GREATWOOD_LOGS}, [('ordo', 5), ('terra', 5), ('aqua', 5)], 'greatwood_boat')
arcane_shaped('thaumium_boat', 'thaumium_boat', ['STS', 'TBT', 'STS'],
              {'S': crystal('aqua'), 'T': it('ingot_thaumium'), 'B': it(f'{NS}:greatwood_boat')},
              [('ignis', 10), ('aqua', 10), ('ordo', 10), ('terra', 10)], 'thaumium_boat')

# ---------------------------------------------------------------- tags, models, blockstates
w(f'data/{NS}/tags/item/lenses.json', {'replace': False, 'values': [f'{NS}:lens_{n}' for n in ('illumine', 'echo', 'evanescent', 'kirlian', 'scholar')]})
w('data/curios/tags/item/belt.json', {'replace': False, 'values': [f'{NS}:lens_case']})
for n in ('lens_illumine', 'lens_echo', 'lens_evanescent', 'lens_kirlian', 'lens_scholar', 'lens_case', 'greatwood_boat', 'thaumium_boat'):
    gen(n)
w(f'assets/{NS}/models/block/evanescent.json', {'parent': 'minecraft:block/cube_all', 'render_type': 'minecraft:translucent',
                                                'textures': {'all': f'{NS}:block/evanescent'}})
block_state_simple('evanescent')

# ---------------------------------------------------------------- art
copy_from_jar({'textures/items/lensfire.png': 'item/lens_illumine.png', 'textures/items/lenswater.png': 'item/lens_echo.png',
               'textures/items/lensearth.png': 'item/lens_evanescent.png', 'textures/items/lensair.png': 'item/lens_kirlian.png',
               'textures/items/lensorderentropy.png': 'item/lens_scholar.png', 'textures/items/lenscase.png': 'item/lens_case.png',
               'textures/items/boatgreatwood.png': 'item/greatwood_boat.png', 'textures/items/boatthaumium.png': 'item/thaumium_boat.png',
               'textures/fx/ripple.png': 'fx/ripple.png'})

def noise(x, y, s):
    return ((x * 73856093) ^ (y * 19349663) ^ (s * 83492791)) % 97 / 97.0

def evanescent():
    # as the original's blocks/evanescent.png (Horizons' own, LGPL): one flat green at alpha 32, no frame, so a revealed patch
    # reads as one tinted window, not nine panes
    return [(0, 255, 63, 32)] * 256
write_png(os.path.join(A, 'textures/block/evanescent.png'), 16, 16, evanescent())

def vortex():
    px = []
    for y in range(64):
        for x in range(64):
            dx, dy = x - 31.5, y - 31.5
            r = math.hypot(dx, dy)
            th = math.atan2(dy, dx)
            fall = max(0.0, 1.0 - r / 31.0)
            arms = 0.5 + 0.5 * math.cos(3 * th - r * 0.28)
            a = (arms ** 2) * fall ** 0.8
            core = max(0.0, 1.0 - r / 5.0)
            a = min(1.0, a + core)
            px.append((235, int(40 + 60 * core), int(50 + 60 * core), int(255 * a)))
    return px
write_png(os.path.join(A, 'textures/fx/vortex.png'), 64, 64, vortex())

def wheel():
    px = []
    for y in range(96):
        for x in range(96):
            r = math.hypot(x - 47.5, y - 47.5)
            if r <= 47:
                c = (22, 16, 36, 150)
                if r >= 44.5:
                    c = (205, 175, 95, 230)
                elif 11 <= r <= 12.5:
                    c = (205, 175, 95, 200)
                elif r < 11:
                    c = (40, 30, 62, 190)
                px.append(c)
            else:
                px.append((0, 0, 0, 0))
    return px
write_png(os.path.join(A, 'textures/gui/lens_wheel.png'), 96, 96, wheel())

# The boat entities have no texture of their own: ArcaneBoatRenderer tints a vanilla boat texture, by reference (art rule).
for stale in ('greatwood_boat', 'thaumium_boat'):
    p = os.path.join(A, 'textures/entity/%s.png' % stale)
    if os.path.exists(p):
        os.remove(p)

# The Thaumium Boat's runes (user decision D1): our own glyph, a three-pronged water mark for a hull that sails lava, drawn in
# the art kit's aqua-crystal ramp (lit from above: brightest prong tips, darkest stem) on a clear sheet in the 1.21 boat UV
# (128 x 64). ArcaneBoatRenderer draws it untinted over the tinted vanilla hull. Nothing is taken from the original
# boatthaumium.png except where it puts its rune (hull sides, toward one end, and the ends) and that it is blue.
# Outer (south) faces of the vanilla BoatModel boxes, 6 px tall: back 22..39 x 21..26, front 20..35 x 29..34,
# right 32..59 x 37..42, left 32..59 x 45..50.
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', '..', 'tools', 'art-style'))
from artkit import tone as kit_tone
RUNE = ['3.3.3',
        '2.3.2',
        '.222.',
        '..1..']

def boat_runes():
    px = [(0, 0, 0, 0)] * (128 * 64)
    def rune(x0, y0):
        for j, row in enumerate(RUNE):
            for i, c in enumerate(row):
                if c != '.':
                    px[(y0 + j) * 128 + x0 + i] = kit_tone('crystal_aqua', int(c))[:3] + (255,)
    rune(22 + 6, 22)      # back end, centred (18 wide)
    rune(20 + 5, 30)      # front end, centred (16 wide)
    rune(32 + 4, 38)      # right side, 4 px from one end
    rune(32 + 19, 46)     # left side: mirrored, so both runes sit at the same end of the hull
    return px
write_png(os.path.join(A, 'textures/entity/thaumium_boat_runes.png'), 128, 64, boat_runes())

def case_gui():
    """176 x 233 on a 256 x 256 sheet: grey panel, a darker lens shelf of 6 x 3 wells at (37, 51), then the inventory wells."""
    W = H = 256
    px = [(0, 0, 0, 0)] * (W * H)
    def put(x, y, c):
        if 0 <= x < W and 0 <= y < H:
            px[y * W + x] = c
    for y in range(233):
        for x in range(176):
            edge = x in (0, 175) or y in (0, 232)
            put(x, y, (60, 60, 66, 255) if edge else (198, 198, 198, 255))
    for y in range(44, 110):
        for x in range(30, 146):
            put(x, y, (74, 62, 104, 255) if (x in (30, 145) or y in (44, 109)) else (96, 82, 134, 255))
    def well(sx, sy, lens):
        for y in range(sy - 1, sy + 17):
            for x in range(sx - 1, sx + 17):
                inner = sx <= x < sx + 16 and sy <= y < sy + 16
                put(x, y, (24, 20, 40, 255) if inner and lens else ((139, 139, 139, 255) if inner else (55, 55, 55, 255)))
    for i in range(18):
        well(37 + 18 * (i % 6), 51 + 18 * (i // 6), True)
    for row in range(3):
        for col in range(9):
            well(8 + 18 * col, 151 + 18 * row, False)
    for col in range(9):
        well(8 + 18 * col, 209, False)
    return W, H, px
gw, gh, gpx = case_gui()
write_png(os.path.join(A, 'textures/gui/lens_case.png'), gw, gh, gpx)
print('H5 lenses data done')

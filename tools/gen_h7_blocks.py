"""H7-3a: the blocks and mobs of the plane's finished passes. Models, blockstates, loot, tags, aspects and own art for Eye Cluster, Bone,
Lump of Flesh, Metal/Wooden Spike and Tooth (the original's spike.obj, baked to the floor mount at the original's 0.35 scale, textures re-rolled
so the cone's wrapped u coordinates stay inside 0..1), the sixteen dye Crystals, the Deep Crystal (animated), the Primordial Fossil, the Meat and
Mercurial Slime textures and the Leviathan research entry. Lang: lang_h7_blocks.py. Run from the module root via gen_all.py (after gen_h7_plane.py).

Original Horizons assets reused (LGPL, credited in CREDITS.md): models/spike.obj and metalspike/woodenspike/toothspike.png, entity/meatslime.png and mercurialslime.png. The .mtl is written fresh."""
import math, os, random, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

REF = '../../reference/unpacked/ThaumicHorizons-1.9.0/assets/thaumichorizons/textures/models'
DYES = ['white', 'orange', 'magenta', 'light_blue', 'yellow', 'lime', 'pink', 'gray', 'light_gray', 'cyan', 'purple', 'blue', 'brown', 'green', 'red', 'black']
DYE_RGB = {'white': (240, 240, 240), 'orange': (235, 130, 40), 'magenta': (200, 80, 190), 'light_blue': (90, 180, 230), 'yellow': (250, 215, 60),
           'lime': (130, 205, 40), 'pink': (240, 140, 170), 'gray': (70, 80, 85), 'light_gray': (160, 160, 155), 'cyan': (25, 155, 160),
           'purple': (135, 50, 185), 'blue': (55, 65, 170), 'brown': (130, 85, 50), 'green': (95, 125, 30), 'red': (175, 45, 40), 'black': (30, 30, 35)}
SPIKES = {'metal_spike': ('metalspike', 'Metal'), 'wooden_spike': ('woodenspike', 'Wood'), 'tooth': ('toothspike', 'Tooth')}
SPIKE_SCALE = 0.35  # the original's TileSpikeRender glScalef(0.35)
SPIKE_LIFT = 1.45   # and its glTranslatef(0, 1.45) along the mount axis, in scaled units


def tag_add(path, values):
    """Read-modify-write a tag file shared with other generators."""
    full = os.path.join(ROOT, path)
    cur = r(path) if os.path.exists(full) else {'replace': False, 'values': []}
    for v in values:
        if v not in cur['values']:
            cur['values'].append(v)
    w(path, cur)


def cube(name, render=None):
    m = {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'{NS}:block/{name}'}}
    if render:
        m['render_type'] = render
    w(f'assets/{NS}/models/block/{name}.json', m)
    w(f'assets/{NS}/models/item/{name}.json', {'parent': f'{NS}:block/{name}'})
    block_state_simple(name)


def loot_count(name, item, lo, hi, fortune=False):
    fn = [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': float(lo), 'max': float(hi)}}]
    if fortune:
        fn.append({'function': 'minecraft:apply_bonus', 'enchantment': 'minecraft:fortune', 'formula': 'minecraft:uniform_bonus_count',
                   'parameters': {'bonusMultiplier': 1}})
    w(f'data/{NS}/loot_table/blocks/{name}.json', {
        'type': 'minecraft:block', 'random_sequence': f'{NS}:blocks/{name}',
        'pools': [{'rolls': 1.0, 'bonus_rolls': 0.0, 'conditions': [{'condition': 'minecraft:survives_explosion'}],
                   'entries': [{'type': 'minecraft:item', 'name': item, 'functions': fn}]}]})


# ---------------------------------------------------------------- plain blocks
for n in ('eye_cluster', 'bone', 'lump_of_flesh', 'primordial_fossil'):
    cube(n)
loot_count('eye_cluster', 'minecraft:spider_eye', 3, 5, True)       # original: 3 + rand(3) spider eyes (+ fortune)
loot_count('bone', 'minecraft:bone', 3, 5)                          # original: 3 + rand(3) bone
loot_count('lump_of_flesh', 'minecraft:bone', 3, 5, True)            # original BlockFlesh: 3 + rand(3) bones (+ fortune); user 2026-12-01
drop_self_loot('primordial_fossil')

for d in DYES:
    cube(f'crystal_{d}', 'minecraft:translucent')
    drop_self_loot(f'crystal_{d}')
w(f'assets/{NS}/models/block/deep_crystal.json', {'parent': 'minecraft:block/cube_all', 'render_type': 'minecraft:translucent',
                                                  'textures': {'all': f'{NS}:block/deep_crystal'}})
w(f'assets/{NS}/models/item/deep_crystal.json', {'parent': f'{NS}:block/deep_crystal'})
block_state_simple('deep_crystal')
drop_self_loot('deep_crystal')

# ---------------------------------------------------------------- spikes: the original OBJ, baked for the floor mount (tip up)
def read_text(path):
    with open(path, encoding='utf-8') as f:
        return f.read().splitlines()

lines = []
for line in read_text(os.path.join(REF, 'spike.obj')):
    if line.startswith('mtllib'):
        lines.append('mtllib spike.mtl')
    elif line.startswith('usemtl'):
        lines.append('usemtl tex')
    elif line.startswith('v '):
        x, y, z = (float(t) for t in line.split()[1:4])
        lines.append(f'v {0.5 + SPIKE_SCALE * x:.5f} {0.5 - SPIKE_SCALE * SPIKE_LIFT + SPIKE_SCALE * y:.5f} {0.5 + SPIKE_SCALE * z:.5f}')
    elif line.startswith('vt '):
        u, v = float(line.split()[1]), float(line.split()[2])
        lines.append(f'vt {u + 1.0 / 12.0:.5f} {v:.5f}')
    else:
        lines.append(line)
os.makedirs(os.path.join(A, 'models/block'), exist_ok=True)
with open(os.path.join(A, 'models/block/spike.obj'), 'w', newline='\n') as f:
    f.write('\n'.join(lines) + '\n')
with open(os.path.join(A, 'models/block/spike.mtl'), 'w', newline='\n') as f:
    f.write('newmtl tex\nmap_Kd #tex\n')

# tip direction -> blockstate rotation (the model's tip is +y; x90 turns the tip to north, the y turns follow the compass)
ROT = {'up': {}, 'down': {'x': 180}, 'north': {'x': 90}, 'east': {'x': 90, 'y': 90}, 'south': {'x': 90, 'y': 180}, 'west': {'x': 90, 'y': 270}}
for name, (tex, label) in SPIKES.items():
    wid, hei, px = read_png(open(os.path.join(REF, tex + '.png'), 'rb').read())
    rolled = [px[y * wid + (x - 11) % wid] for y in range(hei) for x in range(wid)]
    write_png(os.path.join(A, 'textures/block', f'{name}.png'), wid, hei, rolled)
    w(f'assets/{NS}/models/block/{name}.json', {
        'loader': 'neoforge:obj', 'model': f'{NS}:models/block/spike.obj', 'flip_v': True, 'automatic_culling': False, 'render_type': 'minecraft:cutout',
        'textures': {'tex': f'{NS}:block/{name}', 'particle': f'{NS}:block/{name}'}})
    w(f'assets/{NS}/models/item/{name}.json', {
        'parent': f'{NS}:block/{name}', 'display': {
            'gui': disp([0, -3, 0], [30, 225, 0], 0.6), 'ground': disp([0, 1, 0], [0, 0, 0], 0.4), 'fixed': disp([0, -3, 0], [0, 180, 0], 0.6),
            'thirdperson_righthand': disp([0, 2, 0], [75, 45, 0], 0.4), 'firstperson_righthand': disp([0, 0, 0], [0, 45, 0], 0.5)}})
    w(f'assets/{NS}/blockstates/{name}.json', {'variants': {f'facing={f}': {'model': f'{NS}:block/{name}', **rot} for f, rot in ROT.items()}})
    drop_self_loot(name)

# ---------------------------------------------------------------- tags and aspects
tag_add('data/minecraft/tags/block/mineable/pickaxe.json',
        [f'{NS}:{n}' for n in ('bone', 'primordial_fossil', 'deep_crystal', 'metal_spike', 'tooth')] + [f'{NS}:crystal_{d}' for d in DYES])
tag_add('data/minecraft/tags/block/mineable/axe.json', [f'{NS}:wooden_spike'])
tag_add('data/minecraft/tags/block/mineable/hoe.json', [f'{NS}:eye_cluster', f'{NS}:lump_of_flesh'])
tag_add('data/minecraft/tags/block/needs_stone_tool.json', [f'{NS}:primordial_fossil'])

add_item_aspects('eye_cluster', [('sensus', 4), ('bestia', 2)])
add_item_aspects('bone', [('mortuus', 4)])
add_item_aspects('lump_of_flesh', [(CORPUS, 4)])
add_item_aspects('metal_spike', [('aversio', 6), ('metallum', 6)])
add_item_aspects('wooden_spike', [('aversio', 6), ('herba', 6)])
add_item_aspects('tooth', [('aversio', 6), ('bestia', 6)])
for d in DYES:
    add_item_aspects(f'crystal_{d}', [('vitreus', 4)])
add_item_aspects('deep_crystal', [('vitreus', 4), ('lux', 4), ('permutatio', 2)])
add_item_aspects('primordial_fossil', [('alienis', 16), ('mortuus', 8)])
add_entity_aspects('meat_slime', [('bestia', 6), ('aqua', 6), ('desiderium', 4)])
add_entity_aspects('mercurial_slime', [('metallum', 8), ('aqua', 6), ('permutatio', 4)])
# h8 S4 (user 2026-11-30, docs/design/h8-decisions.md): the original registered no entity aspects for any slime; these follow the two above
add_entity_aspects('volt_slime', [('potentia', 6), ('aqua', 6), ('aversio', 4)])
add_entity_aspects('med_slime', [('victus', 10), ('aqua', 6)])

# ---------------------------------------------------------------- research: Primordial Fossils (lost: found by picking up a fossil; original cell 20,10, round, text only)
# the flag the entry waits on is the host's own scan key of the fossil item (a scan learns it; picking the fossil up does too, see FossilPickup)
entry('leviathan', 20, 10, f'{NS}:primordial_fossil', [f'{NS}:pocket_plane', f'~{T}:scanned/item/{NS}/primordial_fossil'], [], [], meta=['hidden', 'round'], complexity=1, autounlock=True)

# spawn egg models
for e in ('meat_slime', 'mercurial_slime', 'volt_slime', 'med_slime'):
    spawn_egg_model(e)


# ---------------------------------------------------------------- art
def save(path, wid, hei, px):
    write_png(os.path.join(A, 'textures', path), wid, hei, px)

def shade(c, f, a=255):
    return (max(0, min(255, int(c[0] * f))), max(0, min(255, int(c[1] * f))), max(0, min(255, int(c[2] * f))), a)

def tex_eye():
    rnd = random.Random(31)
    px = [shade((150, 70, 120), 0.8 + rnd.random() * 0.35) for _ in range(256)]
    for cx, cy in ((4, 4), (11, 5), (6, 11), (13, 12)):
        for dy in range(-2, 3):
            for dx in range(-2, 3):
                d = dx * dx + dy * dy
                x, y = cx + dx, cy + dy
                if d <= 5 and 0 <= x < 16 and 0 <= y < 16:
                    px[y * 16 + x] = (240, 240, 225, 255) if d > 1 else ((30, 20, 40, 255) if d == 0 else (70, 200, 120, 255))
    return px

def tex_bone():
    rnd = random.Random(32)
    px = []
    for y in range(16):
        for x in range(16):
            f = 0.86 + 0.1 * math.sin(x * 0.9 + y * 0.3) + rnd.random() * 0.08
            px.append(shade((232, 226, 204), f))
    for x in range(16):
        px[7 * 16 + x] = shade((150, 142, 120), 1.0)
        px[8 * 16 + x] = shade((200, 194, 172), 1.0)
    return px

def tex_flesh():
    rnd = random.Random(33)
    px = []
    for y in range(16):
        for x in range(16):
            v = math.sin(x * 0.8 + math.sin(y * 0.9) * 1.7) * math.sin(y * 0.7 + x * 0.3)
            px.append(shade((205, 80, 96), 0.85 + 0.2 * v + rnd.random() * 0.1))
    return px

def tex_fossil():
    rnd = random.Random(34)
    px = []
    for y in range(16):
        for x in range(16):
            px.append(shade((66, 74, 70), 0.75 + rnd.random() * 0.4))
    for i in range(16):
        for (x, y) in ((i, (i * 5 // 3 + 3) % 16), ((i * 7 + 2) % 16, i)):
            px[y * 16 + x] = shade((40, 230, 140), 0.75 + rnd.random() * 0.4)
            if x + 1 < 16:
                px[y * 16 + x + 1] = shade((24, 150, 100), 1.0)
    return px

def tex_crystal(name, c, seed):
    rnd = random.Random(seed)
    px = []
    for y in range(16):
        for x in range(16):
            facet = ((x + y) // 4 + (x - y) // 5) % 3
            f = (0.78, 1.0, 1.18)[facet] + rnd.random() * 0.08
            edge = x in (0, 15) or y in (0, 15)
            px.append(shade(c, 0.6 if edge else f, 255 if edge else 215))
    for x, y in ((3, 3), (4, 3), (3, 4), (11, 9), (12, 9)):
        px[y * 16 + x] = (255, 255, 255, 235)
    return px

def tex_deep(frame):
    rnd = random.Random(35)
    px = []
    for y in range(16):
        for x in range(16):
            v = 0.5 + 0.5 * math.sin((x + y) * 0.6 + frame * 0.8) * math.cos((x - y) * 0.4 - frame * 0.5)
            px.append((int(40 + 80 * v), int(170 + 80 * v), int(200 + 55 * v), 235))
    for _ in range(5):
        x, y = rnd.randrange(16), (rnd.randrange(16) + frame * 2) % 16
        px[y * 16 + x] = (230, 255, 255, 255)
    return px

save('block/eye_cluster.png', 16, 16, tex_eye())
save('block/bone.png', 16, 16, tex_bone())
save('block/lump_of_flesh.png', 16, 16, tex_flesh())
save('block/primordial_fossil.png', 16, 16, tex_fossil())
for i, d in enumerate(DYES):
    save(f'block/crystal_{d}.png', 16, 16, tex_crystal(d, DYE_RGB[d], 400 + i))
frames = []
for fr in range(8):
    frames.extend(tex_deep(fr))
save('block/deep_crystal.png', 16, 16 * 8, frames)
w(f'assets/{NS}/textures/block/deep_crystal.png.mcmeta', {'animation': {'frametime': 3, 'interpolate': True}})


# the slimes use the original textures unaltered (LGPL, credited; user, 2026-11-23): the 1.7.10 slime UV layout is the vanilla 1.21 one
REF_ENTITY = os.path.join(REF, '..', 'entity')
for ours, orig in (('meat_slime', 'meatslime'), ('volt_slime', 'voltslime'), ('med_slime', 'medslime')):  # mercurial_slime.png is our own redraw (gen_art_redraw.py)
    wid, hei, px = read_png(open(os.path.join(REF_ENTITY, orig + '.png'), 'rb').read())
    save(f'entity/{ours}.png', wid, hei, px)
print('H7-3a blocks done')

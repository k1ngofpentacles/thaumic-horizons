"""H7-3b: the ten planar clouds. Block models and blockstates (cube, one texture for the sides and one for top and bottom, translucent), item models,
the animated side textures and tops, the two rain textures (environment/), aspects (Weather = aer 2), the Unidentifiable Meat items the Tumorous
Cloud sheds (models, art, cooking recipes, aspects) and the lost research Planar Clouds (cell 20,6). Lang: lang_h7_clouds.py. Run from the module
root via gen_all.py (after gen_h7_blocks.py).

Original Horizons assets reused (LGPL, credited in CREDITS.md), copied unaltered: textures/blocks/<kind>cloud(.png/.png.mcmeta) and <kind>cloudtop.png,
textures/environment/rain.png and firerain.png, textures/items/meat.png and meatcooked.png."""
import os, shutil, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

REF = '../../reference/unpacked/ThaumicHorizons-1.9.0/assets/thaumichorizons/textures'
# block name -> original texture base name (metadata order)
CLOUDS = [('cloud', 'cloud'), ('plasma_cloud', 'firecloud'), ('thundercloud', 'thundercloud'), ('acid_cloud', 'acidcloud'),
          ('alloy_cloud', 'alloycloud'), ('tumorous_cloud', 'fleshcloud'), ('vis_cloud', 'viscloud'), ('glyph_cloud', 'glyphcloud'),
          ('spore_cloud', 'sporecloud'), ('animus_cloud', 'animuscloud')]


def copy(src, dst):
    os.makedirs(os.path.dirname(os.path.abspath(dst)), exist_ok=True)
    shutil.copyfile(src, dst)


for name, tex in CLOUDS:
    w(f'assets/{NS}/models/block/{name}.json', {
        'parent': 'minecraft:block/cube_bottom_top', 'render_type': 'minecraft:translucent',
        'textures': {'top': f'{NS}:block/{name}_top', 'bottom': f'{NS}:block/{name}_top', 'side': f'{NS}:block/{name}', 'particle': f'{NS}:block/{name}'}})
    w(f'assets/{NS}/models/item/{name}.json', {'parent': f'{NS}:block/{name}'})
    block_state_simple(name)
    copy(f'{REF}/blocks/{tex}.png', os.path.join(A, 'textures', 'block', f'{name}.png'))
    mc = f'{REF}/blocks/{tex}.png.mcmeta'
    if os.path.exists(mc):
        copy(mc, os.path.join(A, 'textures', 'block', f'{name}.png.mcmeta'))
    copy(f'{REF}/blocks/{tex}top.png', os.path.join(A, 'textures', 'block', f'{name}_top.png'))
    # Weather 2 (original TH:4267) -> ventus 2 with Thaumic Additions; without it the tag entry below gives aer 3 (x1.5, rounded up)
    add_conditional_item_aspects(f'{NS}:{name}', [(VENTUS, 2)], [loaded(ADDITIONS)])
    # no loot table: unbreakable, the wand lifts them whole

# the fallback branch is keyed by a tag of the ten clouds: a data map holds one entry per key (see genlib.add_conditional_item_aspects)
w(f'data/{NS}/tags/item/planar_clouds.json', {'replace': False, 'values': [f'{NS}:{n}' for n, _ in CLOUDS]})
add_conditional_item_aspects(f'#{NS}:planar_clouds', addon_fallback([(VENTUS, 2)], VENTUS, 'aer'), [not_loaded(ADDITIONS)])

copy(f'{REF}/environment/rain.png', os.path.join(A, 'textures', 'environment', 'rain.png'))
copy(f'{REF}/environment/firerain.png', os.path.join(A, 'textures', 'environment', 'firerain.png'))

# ---------------------------------------------------------------- Unidentifiable Meat (original meatTH / meatcookedTH)
gen('unidentifiable_meat')
gen('unidentifiable_cooked_meat')
copy(f'{REF}/items/meat.png', os.path.join(A, 'textures', 'item', 'unidentifiable_meat.png'))
copy(f'{REF}/items/meatcooked.png', os.path.join(A, 'textures', 'item', 'unidentifiable_cooked_meat.png'))
add_item_aspects('unidentifiable_meat', [(CORPUS, 4)])                          # original: Flesh 4
add_item_aspects('unidentifiable_cooked_meat', [(CORPUS, 3), ('ignis', 1)])     # original: Flesh 3, Fire 1
for typ, key, time in (('minecraft:smelting', 'smelting', 200), ('minecraft:smoking', 'smoking', 100), ('minecraft:campfire_cooking', 'campfire_cooking', 600)):
    w(f'data/{NS}/recipe/unidentifiable_cooked_meat_{key}.json', {
        'type': typ, 'category': 'food', 'cookingtime': time, 'experience': 0.35,
        'ingredient': {'item': f'{NS}:unidentifiable_meat'}, 'result': {'id': f'{NS}:unidentifiable_cooked_meat'}})

# ---------------------------------------------------------------- research: Planar Clouds (original cell 20,6, lost, round, parent pocketPlane, 3 pages)
# the flag the entry waits on is the host's scan key of the Cloud item (a scan learns it; picking up any cloud does too, see CloudPickup)
entry('planar_clouds', 20, 6, f'{NS}:cloud', [f'{NS}:pocket_plane', f'~{T}:scanned/item/{NS}/cloud'], [], [], meta=['hidden', 'round'], complexity=1,
      stages=3, autounlock=True)

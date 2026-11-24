"""H7-5: void-craft products. Research Wisp Propagation, Crystalline Wand, Void Putty and Voidling Golems (original cells 15,6 / 15,10 /
16,9 / 16,7), the Inert Crystal Wand arcane recipe (original TH 2079: shaped __B / _C_ / B__, Mixed Crystal Cluster centre, Balanced Shards),
the Mixed Crystal Cluster tag (the six non-flux host crystal clusters), the putty repair special recipe, item models and aspects, and the
original art (Horizons, LGPL, credited in CREDITS.md): items/crystalwand.png, items/voidputty.png, models/crystalRod.png, crystalCap.png and

TC4 -> Thaumaturge: MAGIC praecantatio, CRYSTAL vitreus, LIFE victus, ENERGY potentia, EXCHANGE permutatio, CRAFT fabrico, METAL metallum,
VOID vacuos, MOTION motus, SOUL spiritus, MAN humanus. The wand's 25 000 cV is the crystal rod's capacity 250 (code); recipe cost 25 of each primal."""
import os, shutil, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

REF = '../../reference/unpacked/ThaumicHorizons-1.9.0/assets/thaumichorizons/textures'
PR = f'{NS}:planar_rift'


def copy(src, dst):
    os.makedirs(os.path.dirname(os.path.abspath(dst)), exist_ok=True)
    shutil.copyfile(src, dst)


# ---------------------------------------------------------------- research (original cells; hidden)
entry('wisp_spawn', 15, 6, f'{NS}:wisp_essence', [PR], [('praecantatio', 2), ('vitreus', 2), ('victus', 2)], meta=['hidden'], complexity=1)
entry('crystal_wand', 15, 10, f'{NS}:inert_crystal_wand', [PR], [('praecantatio', 4), ('vitreus', 4), ('potentia', 4)],
      [f'{NS}:arcane_workbench/inert_crystal_wand'], meta=['hidden'], complexity=2)
entry('void_putty', 16, 9, f'{NS}:void_putty', [PR], [('permutatio', 3), ('fabrico', 3), ('metallum', 3)], meta=['hidden'], complexity=2)
entry('void_golem', 16, 7, f'{NS}:golem_powder', [PR, f'~{NS}:golem_powder'], [('vacuos', 2), ('motus', 2), ('spiritus', 2), ('humanus', 2)],
      warp=1, meta=['hidden'], complexity=1)

# ---------------------------------------------------------------- recipe: Inert Crystal Wand
w(f'data/{NS}/tags/item/mixed_crystal_clusters.json', {'replace': False, 'values': [f'{T}:crystal_{p}' for p in PRIMALS]})
arcane_shaped('inert_crystal_wand', 'crystal_wand', ['  B', ' C ', 'B  '],
              {'B': {'tag': 'c:balanced_shards'}, 'C': {'tag': f'{NS}:mixed_crystal_clusters'}},
              [(p, 25) for p in PRIMALS], 'inert_crystal_wand')

# ---------------------------------------------------------------- the putty repair (special recipe, no data)
w(f'data/{NS}/recipe/crafting/void_putty_repair.json', {'type': f'{NS}:void_putty_repair', 'category': 'misc'})

# ---------------------------------------------------------------- items, art, aspects
for name, src in (('inert_crystal_wand', 'items/crystalwand.png'), ('void_putty', 'items/voidputty.png')):
    gen(name)
    copy(f'{REF}/{src}', os.path.join(A, 'textures', 'item', f'{name}.png'))
copy(f'{REF}/models/crystalRod.png', os.path.join(A, 'textures', 'models', 'wand_rod_crystal.png'))
copy(f'{REF}/models/crystalCap.png', os.path.join(A, 'textures', 'models', 'wand_cap_crystal.png'))
add_item_aspects('void_putty', [('vacuos', 4), ('permutatio', 4), ('metallum', 2)])
add_item_aspects('inert_crystal_wand', [('vitreus', 12), ('praecantatio', 6), ('potentia', 6)])
print('H7-5 void craft data done')

"""H8 step 2: Meat Nugget, Suicide Injection, Alternate Golem Bell research (S1 a, S2 a, S3 a of docs/design/h8-decisions.md).
Original art items/meatnugget.png (Horizons, LGPL, credited in CREDITS.md). Run from the module root.

TC4 -> Thaumaturge: FLESH corpus, ORDER ordo, ENERGY potentia, CRYSTAL vitreus."""
import os, shutil, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

REF = '../../reference/unpacked/ThaumicHorizons-1.9.0/assets/thaumichorizons/textures'

# ---------------------------------------------------------------- Meat Nugget (original itemMeatNugget, food 1 / 0.1)
gen('meat_nugget')
os.makedirs(os.path.join(A, 'textures', 'item'), exist_ok=True)
shutil.copyfile(f'{REF}/items/meatnugget.png', os.path.join(A, 'textures', 'item', 'meat_nugget.png'))
add_item_aspects('meat_nugget', [(CORPUS, 1)])                                   # original: Flesh 1
# S1 a: the host's Triple Meat Treat takes any three items of this tag plus sugar.
w('data/thaumaturge/tags/item/meat_chunks.json', {'replace': False, 'values': [f'{NS}:meat_nugget']})
# original TH.java 762: smelting bonus of the Unidentifiable Meat; chance and count as the host's own meat entries
w('data/thaumaturge/data_maps/item/infernal_bonus.json', {'values': {
    f'{NS}:unidentifiable_meat': [{'chance': 0.33, 'count': 1, 'items': f'{NS}:meat_nugget'}]}})

# ---------------------------------------------------------------- Suicide Injection (original itemSuicidePill, no recipe)
gen('suicide_injection', tex='warded_syringe')                                    # the original used syringeEmpty
w(f'data/{NS}/damage_type/suicide.json', {'exhaustion': 0.0, 'message_id': f'{NS}.suicide', 'scaling': 'never'})
w('data/minecraft/tags/damage_type/bypasses_armor.json', {'replace': False, 'values': [f'{NS}:suicide']})

# ---------------------------------------------------------------- Alternate Golem Bell (original TH.java 787-813)
# Original TH.java:793-813: no parents, setConcealed, sibling GOLEMBELL. TC4's "concealed" hides an entry only until its
# parents are done, so with none it was open from the start; the sibling is granted on completion (the host's bell has no
# research to grant). Lane review 2026-11-30: open root entry, no parents, not hidden.
entry('alternate_golem_bell', -2, 0, 'thaumaturge:golem_bell', [],
      [('ordo', 2), ('potentia', 2), ('vitreus', 3)], [f'{NS}:arcane_workbench/alternate_golem_bell'], complexity=1, stages=1)
w(f'data/{NS}/recipe/arcane_workbench/alternate_golem_bell.json', {
    'type': f'{T}:arcane_workbench_shaped', 'pattern': ['QQ ', 'QQ ', '  S'],
    'key': {'Q': {'tag': 'c:gems/quartz'}, 'S': {'tag': 'c:rods/wooden'}}, **arcane_costs([('ordo', 5)]),
    'research': gate('alternate_golem_bell', None), 'result': {'count': 1, 'id': f'{T}:golem_bell'}})
print('H8 small items data done')

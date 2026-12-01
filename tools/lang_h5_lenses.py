"""H5 cycle 2 lang: the lenses, the Lens Case, the Evanescent block, the boats and the B key. Read-modify-write of en_us.json after the other
lang scripts (via gen_all.py). Original text through o(); port-only strings are literals. Run from the module root."""
import json
NS = 'thaumichorizons'
PATH = f'src/main/resources/assets/{NS}/lang/en_us.json'
old = {}
for line in open('tools/original/en_US.lang', encoding='utf-8'):
    line = line.rstrip('\r\n')
    if '=' in line and not line.startswith('#'):
        k, v = line.split('=', 1); old[k.strip()] = v
def o(k): return old[k]
L = json.load(open(PATH, encoding='utf-8'))

ENTRIES = {
    'lens_fire': ('lensFire', 'Lenses live in the goggles you wear, on your head or among your trinkets. Holding the B key brings up the lens wheel, and a lens is chosen by moving the mouse toward it and letting go.<BR>The lens comes out again when Shift and B are pressed together. Loose lenses in your inventory and the lenses in a Lens Case, in your inventory or on your belt, are all on the wheel. The Illumine lens gives night vision out of water without showing the potion icon, and never removes a real night vision potion.'),
    'lens_water': ('lensWater', 'The Echo lens gives night vision only while your eyes are under water, and clears the blue water tint from the screen. A real night vision potion is left alone.'),
    'lens_earth': ('lensEarth', 'Look at a block: the nine blocks around it on that face turn clear, so you can look one block deeper. Blocks with tile entities or light, and blocks that are not whole cubes, stay solid. The real blocks are not changed, and you can still mine the block you look at.'),
    'lens_air': ('lensAir', 'First person only. Living creatures within 24 blocks show as ripples, undead as a red vortex, even through walls.'),
    'lens_order_entropy': ('lensOrderEntropy', 'Look at something you have not scanned: a bar fills for four seconds and the scan completes by itself, as a thaumometer scan would. Things you already know show their name and aspects above the crosshair.'),
    'lens_case': ('lensCase', 'Used in hand, the case opens like a focus pouch and holds eighteen lenses, one to each of its six by three spaces. Worn on the belt, its lenses join the lens wheel, but there it cannot be opened.'),
    'greatwood_boat': ('greatwoodBoat', 'It is nearly a third faster than an oak boat. It goes on the water like any other boat, and dispensers can place it too.'),
    'thaumium_boat': ('thaumiumBoat', 'It is about two fifths faster than an oak boat. It floats on lava as on water, cannot burn, puts out whoever rides it and keeps them fire resistant, and its drop cannot be destroyed by fire. The fire on your screen is hidden while you ride it.'),
}
for rid, (orig, note) in ENTRIES.items():
    L[f'research.{NS}.{rid}.title'] = o(f'tc.research_name.{orig}').strip()
    L[f'research.{NS}.{rid}.stage_0'] = o(f'{orig}1')
    L[f'research.{NS}.{rid}.stage_1'] = note

L[f'item.{NS}.lens_illumine'] = o('item.LensFire.name')
L[f'item.{NS}.lens_echo'] = o('item.LensWater.name')
L[f'item.{NS}.lens_evanescent'] = o('item.LensEarth.name')
L[f'item.{NS}.lens_kirlian'] = o('item.LensAir.name')
L[f'item.{NS}.lens_scholar'] = o('item.LensOrderEntropy.name')
L[f'item.{NS}.lens_case'] = o('item.lensCase.name')
L[f'item.{NS}.greatwood_boat'] = o('item.boatGreatwood.name')
L[f'item.{NS}.thaumium_boat'] = o('item.boatThaumium.name')
L[f'item.{NS}.lens.hint'] = 'Worn in goggles: hold B to choose a lens.'
L[f'item.{NS}.lens.worn'] = 'Lens: %s'
L[f'item.{NS}.lens_case.count'] = 'Lenses: %s / %s'
L[f'block.{NS}.evanescent'] = o('tile.ThaumicHorizons_evanescent.name')
L[f'entity.{NS}.greatwood_boat'] = o('entity.ThaumicHorizons.BoatGreatwood.name')
L[f'entity.{NS}.thaumium_boat'] = o('entity.ThaumicHorizons.BoatThaumium.name')
L['key.thaumichorizons.change_lens'] = 'Change Arcane Lens'
L.setdefault('key.categories.thaumichorizons', 'Thaumic Horizons')

with open(PATH, 'w', encoding='utf-8') as f:
    json.dump(L, f, indent=2, ensure_ascii=False); f.write('\n')
print('horizons lenses lang done')

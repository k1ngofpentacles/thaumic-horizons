"""H7-3a lang: the plane's feature blocks, the two slimes, their spawn eggs and the Primordial Fossils research. Read-modify-write of en_us.json
(runs after lang_h7_plane.py via gen_all.py). Original text through o(). Run from the module root."""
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

L[f'block.{NS}.eye_cluster'] = o('tile.ThaumicHorizons_eye.name')
L[f'block.{NS}.bone'] = o('tile.ThaumicHorizons_bone.name')
L[f'block.{NS}.lump_of_flesh'] = o('tile.ThaumicHorizons_flesh.name')
L[f'block.{NS}.metal_spike'] = o('tile.ThaumicHorizons_spike.name')
L[f'block.{NS}.wooden_spike'] = o('tile.ThaumicHorizons_spikeWood.name')
L[f'block.{NS}.tooth'] = o('tile.ThaumicHorizons_spikeTooth.name')
DYES = ['white', 'orange', 'magenta', 'light_blue', 'yellow', 'lime', 'pink', 'gray', 'light_gray', 'cyan', 'purple', 'blue', 'brown', 'green', 'red', 'black']
for i, d in enumerate(DYES):
    L[f'block.{NS}.crystal_{d}'] = o(f'tile.ThaumicHorizons_crystal.{i}.name')
L[f'block.{NS}.deep_crystal'] = o('tile.ThaumicHorizons_deepcrystal.name')
L[f'block.{NS}.primordial_fossil'] = o('tile.ThaumicHorizons_leviathan.name')
L[f'entity.{NS}.meat_slime'] = o('entity.ThaumicHorizons.MeatSlime.name')
L[f'entity.{NS}.mercurial_slime'] = o('entity.ThaumicHorizons.MercurialSlime.name')
L[f'entity.{NS}.volt_slime'] = o('entity.ThaumicHorizons.VoltSlime.name')
L[f'entity.{NS}.med_slime'] = o('entity.ThaumicHorizons.MedSlime.name')
L[f'item.{NS}.volt_slime_spawn_egg'] = 'Volt Slime Spawn Egg'
L[f'item.{NS}.med_slime_spawn_egg'] = 'Medslime Spawn Egg'
L[f'item.{NS}.meat_slime_spawn_egg'] = 'Meat Slime Spawn Egg'
L[f'item.{NS}.mercurial_slime_spawn_egg'] = 'Mercurial Slime Spawn Egg'
L[f'research.{NS}.leviathan.title'] = o('tc.research_name.leviathan')
L[f'research.{NS}.leviathan.stage_0'] = o('leviathan1')
L[f'research.{NS}.leviathan.stage_1'] = o('leviathan2')

with open(PATH, 'w', encoding='utf-8') as f:
    json.dump(L, f, indent=2, ensure_ascii=False); f.write('\n')
print('horizons blocks lang done')

"""H7-2 lang: the Pocket Plane research entry, the plane blocks and the player messages. Read-modify-write of en_us.json (runs after
lang_h7_rift.py via gen_all.py). Original text through o(); port-only strings are literals. Run from the module root."""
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

BR = '<BR>'
L[f'research.{NS}.pocket_plane.title'] = o('tc.research_name.pocketPlane')
L[f'research.{NS}.pocket_plane.stage_0'] = o('pocketPlane1')
L[f'research.{NS}.pocket_plane.stage_1'] = (o('pocketPlane2') + BR + o('pocketPlane3') + BR +
    'Drop a primordial pearl into a rift held by six attenuators. The pearl is used up and the plane takes its shape from the rift: its radius, colour, '
    'terrain, caves and ores from the rift\'s aspects. Walk into the rift to go in, and into the vortex at the centre of the plane to come out. '
    'Planes are shared: anyone may walk in through the rift, and the vortex inside never closes, even if the rift is gone.')

L[f'block.{NS}.planar_boundary'] = o('tile.ThaumicHorizons_void.name')
L[f'block.{NS}.dust'] = o('tile.ThaumicHorizons_dust.name')
L[f'block.{NS}.brain'] = o('tile.ThaumicHorizons_brain.name')
for p, n in (('aer', 'Air'), ('terra', 'Earth'), ('ignis', 'Fire'), ('aqua', 'Water'), ('ordo', 'Order'), ('perditio', 'Entropy')):
    L[f'block.{NS}.infused_stone_{p}'] = f'{n} Infused Stone'
L['message.thaumichorizons.plane_missing'] = 'The pocket plane cannot be reached.'
L['message.thaumichorizons.plane_origin_gone'] = 'The rift that opened this plane is gone; you are sent home.'

with open(PATH, 'w', encoding='utf-8') as f:
    json.dump(L, f, indent=2, ensure_ascii=False); f.write('\n')
print('horizons plane lang done')

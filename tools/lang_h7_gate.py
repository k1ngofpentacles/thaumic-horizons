"""H7-4 lang: keystone, receptacle, gateway blocks, messages and the Planar Gateways research. Read-modify-write of en_us.json (runs after
lang_h7_clouds.py via gen_all.py). Original text through o(). Run from the module root."""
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
L[f'item.{NS}.planar_keystone'] = o('item.keystoneTH.name')
L[f'item.{NS}.planar_keystone.blank'] = o('item.keystoneBlank.name')
L[f'block.{NS}.keystone_receptacle'] = o('tile.ThaumicHorizons_slot.name')
L[f'block.{NS}.planar_gateway'] = o('tile.ThaumicHorizons_gateway.name')
L[f'block.{NS}.planar_portal'] = 'Planar Portal'
L[f'research.{NS}.planar_keystone.title'] = o('tc.research_name.planarKeystone')
L[f'research.{NS}.planar_keystone.stage_0'] = o('planarKeystone1')
# stale-text fix: the original said 100 vis of each primal, its code drew 250
text2 = o('planarKeystone2').replace('100 vis of each primal', '250 vis of each primal')
assert '250 vis' in text2
L[f'research.{NS}.planar_keystone.stage_1'] = (text2 + BR +
    'A blank keystone is imprinted by using it on the vortex at the center of a plane. The wand that opens a gateway must hold 250 vis of every primal aspect, '
    'which in practice means a primal staff or a sceptre, though the discount of its caps still applies. Nothing is drawn if the frame is wrong or the plane '
    'already has four gateways. Taking the keystone out with an empty hand, or breaking the receptacle or any frame block, closes the gateway.')
L['message.thaumichorizons.gateway_banned'] = 'A gateway cannot be opened here.'
L['message.thaumichorizons.gateway_full'] = 'This plane already has four open gateways.'
L['message.thaumichorizons.gateway_no_frame'] = 'The gateway frame is incomplete.'
L['message.thaumichorizons.gateway_no_vis'] = 'The wand holds too little vis (250 of every primal).'
L['message.thaumichorizons.gateway_gone'] = 'The gateway on the other side has closed.'

with open(PATH, 'w', encoding='utf-8') as f:
    json.dump(L, f, indent=2, ensure_ascii=False); f.write('\n')
print('horizons gate lang done')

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
    'Drop a primordial pearl into a rift held by six attenuators. The pearl is used up and the plane takes its shape from the rift: its radius, color, '
    'terrain, caves and ores from the rift\'s aspects. Walk into the rift to go in, and into the vortex at the center of the plane to come out. '
    'Planes are shared: anyone may walk in through the rift, and the vortex inside never closes, even if the rift is gone.')

# PW-1 (user, 2026-12-01): the page listing each aspect's terms, built from the table the generator wrote (the table is data, so the page is too).
_table = json.load(open(f'src/main/resources/data/{NS}/plane_terms/aspect_terms.json', encoding='utf-8'))
_lines = []
for _asp, _w in _table.items():
    _terms = ', '.join(t.capitalize() for t in _w)
    _lines.append(f'{_asp.split(":")[-1].capitalize()} gives {_terms}.')
L[f'research.{NS}.pocket_plane.stage_1'] += (BR + 'The rift reads each aspect as one or more terms of its own. ' + ' '.join(_lines) + BR +
    'A term that only comes as a small share of an aspect, such as Weather from aer or Cloth from fabrico, shapes the plane only when it makes up '
    'at least one twentieth of the whole (Cloth: one fiftieth). Below that it only tints it. Every aspect you throw in dilutes the rest, '
    'even one that gives no term.')
# lq-260 (user, 2026-12-03): what Spiritus does, so a soul-rich plane is no surprise.
L[f'research.{NS}.pocket_plane.stage_1'] += (BR + 'Spiritus gives Soul. Soul lends a plane only a little life, half as much as Plant or Beast would, and animals walk a plane only '
    'when it is alive enough, or when Beast is among its terms. A plane that is mostly Spiritus is therefore not a plane of beasts. Soul shows itself in the '
    'ground: pockets of soul sand lie buried in the stone, never on the surface. Soul also calls faintly to the glyph clouds and strongly to the animus clouds.')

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

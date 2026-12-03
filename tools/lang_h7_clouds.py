"""H7-3b lang: the ten planar clouds, Unidentifiable Meat, the cloud bolt, the wand message and the Planar Clouds research. Read-modify-write of
en_us.json (runs after lang_h7_blocks.py via gen_all.py). Original text through o(). Run from the module root."""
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

NAMES = ['cloud', 'plasma_cloud', 'thundercloud', 'acid_cloud', 'alloy_cloud', 'tumorous_cloud', 'vis_cloud', 'glyph_cloud', 'spore_cloud', 'animus_cloud']
for i, n in enumerate(NAMES):
    L[f'block.{NS}.{n}'] = o(f'tile.ThaumicHorizons_cloud.{i}.name')
L[f'item.{NS}.unidentifiable_meat'] = o('item.meatTH.name')
L[f'item.{NS}.unidentifiable_cooked_meat'] = o('item.meatcookedTH.name')
L[f'entity.{NS}.cloud_bolt'] = 'Lightning Bolt'
L['message.thaumichorizons.cloud_no_vis'] = 'The wand holds too little Aer to lift the cloud.'
L[f'research.{NS}.planar_clouds.title'] = o('tc.research_name.planarClouds')
L[f'research.{NS}.planar_clouds.stage_0'] = o('planarClouds1')
L[f'research.{NS}.planar_clouds.stage_1'] = o('planarClouds2')
L[f'research.{NS}.planar_clouds.stage_2'] = o('planarClouds3')
# lq-260 (user, 2026-12-03): which aspects of the rift call which clouds forth into a plane.
L[f'research.{NS}.planar_clouds.stage_2'] += ('<BR>Which clouds drift in a plane depends on the aspects the rift held. Mundane clouds answer to aer and aqua, and to the weather.'
    'Thunderclouds answer to potentia and aer. Plasma clouds answer to ignis, potentia and lux. Acid clouds answer to alkimia and mortuus, to vitium and perditio, and faintly to aqua.'
    'Alloy clouds answer to metallum, machina, desiderium and instrumentum. Tumorous clouds answer most of all to corpus, and to bestia, humanus and desiderium.'
    'Vis clouds answer to auram, praecantatio and vitreus. Glyph clouds answer to cognitio and sensus, and faintly to spiritus. '
    'Spore clouds answer to herba and victus. Animus clouds answer to spiritus, fabrico and motus. '
    'The more of a plane is given to one kind, the likelier its clouds are of that kind, and a larger plane holds more of them. '
    'A plane whose aspects call no cloud has none.')

with open(PATH, 'w', encoding='utf-8') as f:
    json.dump(L, f, indent=2, ensure_ascii=False); f.write('\n')
print('horizons clouds lang done')

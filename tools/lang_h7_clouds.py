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

with open(PATH, 'w', encoding='utf-8') as f:
    json.dump(L, f, indent=2, ensure_ascii=False); f.write('\n')
print('horizons clouds lang done')

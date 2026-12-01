"""H4-1 (self-infusion) lang: research, display item names, keys, toggle messages. Read-modify-write of en_us.json, so it runs after
gen_lang.py (via gen_all.py). Original text (LGPL) through o(); port-only strings are literals. Run from the module root."""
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

# (id, original key, stage_0 original keys, stage_1 original keys or literal)
R = [
    ('self_infusion', 'selfInfusion', ['selfInfusion1'], ['selfInfusion2', 'selfInfusion3']),
    # humanInfusion2 (Thaumium Fists) is text for something the original never built: left out by decision
    ('human_infusion', 'humanInfusion', ['humanInfusion1'], ['humanInfusion3', 'humanInfusion4']),
    ('morphic_fingers', 'morphicFingers', ['morphicFingers1'], 'The ingredients go on the pedestals round the vat, as for any other infusion. The M key then opens the workbench.'),
    ('silver_heart', 'silverHeart', ['silverHeart1'], ['silverHeart2']),
    ('synth_skin', 'synthSkin', ['synthSkin1'], 'The ingredients go on the pedestals round the vat, as for any other infusion.'),
    ('amphibious', 'amphibious', ['amphibious1'], 'The ingredients go on the pedestals round the vat, as for any other infusion.'),
    ('warped_tumor', 'warpedTumor', ['warpedTumor1'], 'The ingredients go on the pedestals round the vat, as for any other infusion.'),
    ('spider_climb', 'spiderClimb', ['spiderClimb1'], 'The ingredients go on the pedestals round the vat, as for any other infusion.'),
    ('chameleon_skin', 'chameleonSkin', ['chameleonSkin1'], 'The ingredients go on the pedestals round the vat, as for any other infusion.'),
]
for rid, orig, s0, s1 in R:
    L[f'research.{NS}.{rid}.title'] = o(f'tc.research_name.{orig}')
    # the tumor page has %d for the capacity: ours is the config's (default 50)
    L[f'research.{NS}.{rid}.stage_0'] = '<BR>'.join(o(k) for k in s0).replace('%d', '50')
    L[f'research.{NS}.{rid}.stage_1'] = '<BR>'.join(o(k) for k in s1) if isinstance(s1, list) else s1

for name, orig in [('quicksilver', 'quicksilver'), ('morphic', 'morphic'), ('awakened_blood', 'awakeBlood'), ('diamondflesh', 'diamondSkin'),
                   ('silverwood_heart', 'silverHeart'), ('synthskin', 'synthSkin'), ('amphibious', 'amphibious'),
                   ('warped_tumor', 'warpedTumor'), ('spider_climb', 'spiderClimb'), ('chameleon_skin', 'chameleonSkin')]:
    L[f'item.{NS}.self_{name}'] = o(f'selfInfusions.{orig}')

L['container.thaumichorizons.fingers'] = o('selfInfusions.morphic').replace('Self: ', '')
L['key.categories.thaumichorizons'] = o('tc.research_category.ThaumicHorizons')
L['key.thaumichorizons.fingers'] = 'Activate Morphic Fingers'
L['key.thaumichorizons.climb'] = 'Toggle Spider Climb'
L['key.thaumichorizons.chameleon'] = 'Toggle Chameleon Skin'
L['message.thaumichorizons.self.climb_on'] = 'Spider Climb enabled.'
L['message.thaumichorizons.self.climb_off'] = 'Spider Climb disabled.'
L['message.thaumichorizons.self.chameleon_on'] = 'Chameleon Skin enabled.'
L['message.thaumichorizons.self.chameleon_off'] = 'Chameleon Skin disabled.'

with open(PATH, 'w', encoding='utf-8') as f:
    json.dump(L, f, indent=2, ensure_ascii=False); f.write('\n')
print('horizons self-infusion lang done')

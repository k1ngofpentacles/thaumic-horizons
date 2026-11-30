"""H8 step 2 lang: Meat Nugget, Suicide Injection (name from the original, tooltip lines and death message ours), Alternate Golem Bell research.
Read-modify-write of en_us.json (runs after lang_h7_craft.py). Original text through o(). Run from the module root."""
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

L[f'item.{NS}.meat_nugget'] = o('item.meatnuggetTH.name')
L[f'item.{NS}.suicide_injection'] = o('item.suicidePill.name')
# the original's two hardcoded tooltip lines (ItemSuicidePill 42-46)
L[f'item.{NS}.suicide_injection.tooltip.1'] = 'For testing purposes only'
L[f'item.{NS}.suicide_injection.tooltip.2'] = 'FDA approval pending'
# no original text for the death message
L[f'death.attack.{NS}.suicide'] = '%1$s tested the injection'
# research_text (548, "Pay Attention") has no slot in the host entry; stage_0 is the page text (549)
L[f'research.{NS}.alternate_golem_bell.title'] = o('tc.research_name.alternateGolemBell')
L[f'research.{NS}.alternate_golem_bell.stage_0'] = o('alternateGolemBell1')

with open(PATH, 'w', encoding='utf-8') as f:
    json.dump(L, f, indent=2, ensure_ascii=False); f.write('\n')
print('horizons h8 small lang done')

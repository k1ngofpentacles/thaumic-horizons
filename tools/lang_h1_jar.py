"""H1 cycle 5 (lane A) lang: the critter jar and the Containment focus. Read-modify-write of en_us.json, so it runs after gen_lang.py
(via gen_all.py). Original text through o(); port-only strings are literals. Run from the module root."""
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

L[f'research.{NS}.focus_containment.title'] = o('tc.research_name.focusContainment')
L[f'research.{NS}.focus_containment.stage_0'] = o('focusContainment1')
L[f'research.{NS}.focus_containment.stage_1'] = o('focusContainment2')

# The jar: "Stasis Jar" empty, "Jarred <creature>", "Jarred Soul" (H2)
L[f'block.{NS}.soul_jar'] = o('item.jarredSoul.0.name')
L[f'item.{NS}.soul_jar.soul'] = o('item.jarredSoul.1.name')
L[f'item.{NS}.soul_jar.jarred'] = o('tile.ThaumicHorizons_soulJar.name').replace('%CRITTER', '%s')
L[f'{NS}.noJar'] = o('thaumichorizons.noJar')
L[f'{NS}.focus.preset'] = 'Pre-inscribed: %s'

# The spell part
L[f'spell.{NS}.containment.name'] = 'Containment'
L[f'spell.{NS}.containment.desc'] = ('Hold on a creature to collapse a pocket of space around it and put it in an empty warded jar from your pack. '
                                      'Injured creatures go sooner. Players, golems and bosses cannot be taken.')
L[f'spell.{NS}.setting.potency'] = 'Potency'
L[f'spell.{NS}.setting.slow'] = o('focus.upgrade.slow.name')
L[f'spell.{NS}.value.containment.slow.off'] = 'Off'
L[f'spell.{NS}.value.containment.slow.i'] = 'Slow'
L[f'spell.{NS}.value.containment.slow.ii'] = 'Slow II'

with open(PATH, 'w', encoding='utf-8') as f:
    json.dump(L, f, indent=2, ensure_ascii=False); f.write('\n')
print('horizons jar lang done')

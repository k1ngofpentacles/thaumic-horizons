"""H2 cycle 2 (lane C) lang: the Animation Powder golem and the Animation focus. Read-modify-write of en_us.json, so it runs after
gen_lang.py (via gen_all.py). Original text through o(); port-only or adapted strings are literals. Run from the module root."""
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

# Research. The original's pages 2 and 3 talk about animation cores and the Advanced Golem infusion; Thaumaturge golems are built from
# parts and work for seals, so the same ideas are said with seals (a deviation, logged in the notes).
L[f'research.{NS}.golem_powder.title'] = o('tc.research_name.golemPowder')
L[f'research.{NS}.golem_powder.stage_0'] = o('golemPowder1')
L[f'research.{NS}.golem_powder.stage_1'] = '<BR>'.join([
    "Particularly complex matter cannot be animated in this fashion. It may be possible to animate a few specific non-cubic blocks.<BR>"
    "Without a seal, such golems operate on basic instincts and do not live long. During their brief existence they will follow their "
    "creator closely, attacking nearby hostile creatures. When a golem's time is up, it will return to the block from which it was created. "
    "You can also de-animate it prematurely with a golemancer's bell.",
    "Should you desire to have your household tasks performed by an animated cake, you can bind one of these temporary constructs with a "
    "golem seal. Once the seal is used on it, it will henceforth behave like a conventional permanent golem, taking work from the seals around "
    "it.<BR>You can pick a permanent golem up by sneaking and right-clicking it, and carry it as an Animated Golem. A temporary one simply "
    "returns to its block."])
L[f'research.{NS}.focus_animation.title'] = o('tc.research_name.focusAnimation')
L[f'research.{NS}.focus_animation.stage_0'] = o('focusAnimation1')
L[f'research.{NS}.focus_animation.stage_1'] = (o('focusAnimation2') + '<BR>The focus can be set to extend the golems\' time, to make them berserk, '
                                                'or to make them explode when they are defeated or their time is up.')

# Items and the entity
L[f'item.{NS}.golem_powder'] = o('item.golemPowder.name')
L[f'item.{NS}.animated_golem'] = o('item.golemPlacer.name')
L[f'entity.{NS}.powder_golem'] = 'Animated %s'
L[f'{NS}.golem.novis'] = 'Not enough vis in your wands to animate this block.'

# The spell part. Vis cost by block (the original displayed 1000 of each primal whatever the block: a display bug fixed here).
L[f'spell.{NS}.animation.name'] = o('item.focusAnimation.name').replace('Wand Focus: ', '')
L[f'spell.{NS}.animation.desc'] = ('Aimed at a solid block, turns it into a golem for 30 seconds, as Animation Powder does. The cost depends on the '
                                    'block: from 5 vis of each primal aspect (dirt, sand) up to 12.5 (iron), taken from the wands in your hotbar '
                                    'on top of the spell\'s own cost, and nothing is spent when the block cannot be animated. '
                                    + o('focus.upgrade.berserk.text').replace('Unless fitted with a non-combat animation core, they', 'They')
                                    + ' ' + o('focus.upgrade.detonation.text'))
L[f'spell.{NS}.setting.extend'] = o('focus.upgrade.golemDuration.name')
L[f'spell.{NS}.setting.berserk'] = o('focus.upgrade.berserk.name')
L[f'spell.{NS}.setting.detonation'] = o('focus.upgrade.detonation.name')
L[f'spell.{NS}.value.animation.berserk.off'] = 'Off'
L[f'spell.{NS}.value.animation.berserk.on'] = o('focus.upgrade.berserk.name')
L[f'spell.{NS}.value.animation.detonation.off'] = 'Off'
L[f'spell.{NS}.value.animation.detonation.on'] = o('focus.upgrade.detonation.name')

with open(PATH, 'w', encoding='utf-8') as f:
    json.dump(L, f, indent=2, ensure_ascii=False); f.write('\n')
print('horizons golem lang done')

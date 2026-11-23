"""H1 cycle 2 (lane A) lang: Blood Alchemy, Shard Transmutation, syringes, Seroconverter. Read-modify-write of en_us.json, so it
runs after gen_lang.py (via gen_all.py). Original text through o(); port-only strings are literals. Run from the module root."""
import json, os
NS = 'thaumichorizons'
PATH = f'src/main/resources/assets/{NS}/lang/en_us.json'
old = {}
for line in open('tools/original/en_US.lang', encoding='utf-8'):
    line = line.rstrip('\r\n')
    if '=' in line and not line.startswith('#'):
        k, v = line.split('=', 1); old[k.strip()] = v
def o(k): return old[k]
L = json.load(open(PATH, encoding='utf-8'))

# Research. The text's "Perfodio" (no such aspect in Thaumaturge) becomes Instrumentum, which carries the haste affinity here.
inj3 = o('essentiaInjection3')
assert 'Perfodio' in inj3
L[f'research.{NS}.essentia_injection.title'] = o('tc.research_name.essentiaInjection')
L[f'research.{NS}.essentia_injection.stage_0'] = o('essentiaInjection1')
L[f'research.{NS}.essentia_injection.stage_1'] = '<BR>'.join([o('essentiaInjection2'), inj3.replace('Perfodio', 'Instrumentum'), o('essentiaInjection4')])
L[f'research.{NS}.shard_trans.title'] = o('tc.research_name.shardTrans')
_st = o('shardTrans1').split('<BR>')
L[f'research.{NS}.shard_trans.stage_0'] = _st[0]
L[f'research.{NS}.shard_trans.stage_1'] = '<BR>'.join(_st[1:])

# Items and block
L[f'item.{NS}.warded_syringe'] = o('item.syringeEmpty.name')
L[f'item.{NS}.blood_syringe'] = o('item.syringeBlood.0.name')
L[f'item.{NS}.blood_sample'] = o('item.syringeSample.name')
L[f'item.{NS}.injection'] = o('item.injection.0.name')
L[f'block.{NS}.seroconverter'] = o('tile.ThaumicHorizons_bloodInfuser.name')
L[f'container.{NS}.seroconverter'] = o('tile.ThaumicHorizons_bloodInfuser.name')
# Port-only strings
L[f'{NS}.tooltip.blood_sample.clone'] = 'Essentia required to clone:'
L[f'{NS}.tooltip.blood_sample.invalid'] = 'INVALID'
L[f'{NS}.seroconverter.single'] = 'Single mode: stops after one injection'
L[f'{NS}.seroconverter.auto'] = 'Automatic mode: keeps making injections'
L[f'{NS}.seroconverter.unknown_aspect'] = 'Unknown essentia'

with open(PATH, 'w', encoding='utf-8') as f:
    json.dump(L, f, indent=2, ensure_ascii=False); f.write('\n')
print('horizons blood lang done')

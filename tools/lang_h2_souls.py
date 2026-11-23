"""H2 cycle 1 (lane A) lang: soul machines, items, research text. Read-modify-write of en_us.json after gen_lang.py. Original text through
o(); port-only strings are literals. Run from the module root (via gen_all.py)."""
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

# research: (id, original key, stage_0 original pages, stage_1 original pages)
R = [
    ('soul_extractor', 'soulExtractor', ['soulExtractor1'], ['soulExtractor2']),
    ('soul_knowledge', 'soulKnowledge', ['soulKnowledge1'], ['soulKnowledge2']),
    ('soul_assembler', 'soulAssembler', ['soulAssembler1'], ['soulAssembler2', 'soulAssembler3']),
    ('clone_villager', 'cloneVillager', ['cloneVillager1'], ['cloneVillager2']),
    ('nightmare', 'nightmare', ['nightmare1'], ['nightmare2']),
    ('clone_self', 'cloneSelf', ['cloneSelf1'], ['cloneSelf2']),
    ('mirror_amulet', 'mirrorAmulet', ['mirrorAmulet1'], []),
]
for rid, orig, p0, p1 in R:
    L[f'research.{NS}.{rid}.title'] = o(f'tc.research_name.{orig}')
    L[f'research.{NS}.{rid}.stage_0'] = '<BR>'.join(o(p) for p in p0)
    # mirrorAmulet has a single original page: its second page is the pairing hint that closes it, so split it there
    L[f'research.{NS}.{rid}.stage_1'] = '<BR>'.join(o(p) for p in p1)
# mirrorAmulet1 is one long page ending in the pairing instruction: stage 0 keeps the story, stage 1 the instruction
paras = o('mirrorAmulet1').split('<BR>')
L[f'research.{NS}.mirror_amulet.stage_0'] = '<BR>'.join(paras[:-1])
L[f'research.{NS}.mirror_amulet.stage_1'] = paras[-1]
# the vat has Victus but no Sano here: the text names the one essentia, sixteen units (original: eight Sano and eight Victus)
cv = L[f'research.{NS}.clone_villager.stage_1']
cv = cv.replace('pumping eight units each of §5Sano§0 and §5Victus§0 essentia', 'pumping sixteen units of §5Victus§0 essentia')
assert 'Sano' not in cv
L[f'research.{NS}.clone_villager.stage_1'] = cv

# blocks and items
L[f'block.{NS}.soul_sieve'] = o('tile.ThaumicHorizons_soulSieve.name')
L[f'block.{NS}.inspiratron'] = o('tile.ThaumicHorizons_inspiratron.name')
L[f'block.{NS}.soulforge'] = o('tile.ThaumicHorizons_soulforge.name')
L[f'block.{NS}.soul_beacon'] = o('tile.ThaumicHorizons_soulBeacon.name')
L[f'item.{NS}.corpse_effigy'] = o('item.corpseEffigy.name')
L[f'item.{NS}.mirrored_amulet'] = o('item.amuletMirror.name')
L[f'item.{NS}.knowledge_fragment'] = 'Knowledge Fragment'
L[f'item.{NS}.lost_soul_spawn_egg'] = 'Lost Soul Spawn Egg'
L[f'entity.{NS}.lost_soul'] = o('entity.ThaumicHorizons.LostSoul.name')
L[f'item.{NS}.soul_jar.soul_named'] = 'Jarred %s Soul'
L[f'container.{NS}.soul_sieve'] = o('tile.ThaumicHorizons_soulSieve.name')
L[f'container.{NS}.inspiratron'] = o('tile.ThaumicHorizons_inspiratron.name')
L[f'{NS}.setBeacon'] = o('thaumichorizons.setBeacon')
L[f'{NS}.fragment.full'] = 'Your mind cannot hold any more.'

with open(PATH, 'w', encoding='utf-8') as f:
    json.dump(L, f, indent=2, ensure_ascii=False); f.write('\n')
print('horizons souls lang done')

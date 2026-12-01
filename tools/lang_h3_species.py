"""H3-1 (species infusions) lang strings, merged into en_us.json by gen_lang.py. Original text (LGPL) comes from
tools/original/en_US.lang; port-only strings are literals."""
import os

NS = 'thaumichorizons'
_old = {}
_path = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'original', 'en_US.lang')
for _line in open(_path, encoding='utf-8'):
    _line = _line.rstrip('\r\n')
    if '=' in _line and not _line.startswith('#'):
        _k, _v = _line.split('=', 1)
        _old[_k.strip()] = _v


def _o(k):
    return _old[k]


_ritual = 'The ingredients go on the pedestals round the vat, as for any other infusion.'

LANG = {
    # research
    f'research.{NS}.cow_infusion.title': _o('tc.research_name.cowInfusion'),
    f'research.{NS}.cow_infusion.stage_0': _o('cowInfusion1'),
    f'research.{NS}.cow_infusion.stage_1': _o('cowInfusion2'),
    f'research.{NS}.sheep_infusion.title': _o('tc.research_name.sheepInfusion'),
    f'research.{NS}.sheep_infusion.stage_0': _o('sheepInfusion1'),
    f'research.{NS}.sheep_infusion.stage_1': _ritual,
    f'research.{NS}.chicken_infusion.title': _o('tc.research_name.chickenInfusion'),
    f'research.{NS}.chicken_infusion.stage_0': _o('chickenInfusion1'),
    f'research.{NS}.chicken_infusion.stage_1': _o('chickenInfusion2'),
    f'research.{NS}.pig_infusion.title': _o('tc.research_name.pigInfusion'),
    f'research.{NS}.pig_infusion.stage_0': _o('pigInfusion1'),
    f'research.{NS}.pig_infusion.stage_1': _o('pigInfusion2'),
    f'research.{NS}.sheeder_infusion.title': _o('tc.research_name.sheederInfusion'),
    f'research.{NS}.sheeder_infusion.stage_0': _o('sheederInfusion1'),
    f'research.{NS}.sheeder_infusion.stage_1': _ritual,
    # items and block
    f'item.{NS}.chocolate_bucket': _o('item.chocolateMilk.name'),
    f'item.{NS}.chocolate_bar': _o('item.chocolate.name'),
    f'item.{NS}.chocolate_ice_cream': _o('item.icecream.name'),
    f'block.{NS}.chocolate_block': _o('tile.ThaumicHorizons_chocolate.name'),
    f'item.{NS}.tenebrous_egg': _o('item.inkEgg.name'),
    f'item.{NS}.golden_egg': _o('item.goldEgg.name'),
    f'item.{NS}.species_cow': _o('tc.research_name.cowInfusion'),
    f'item.{NS}.species_sheep': _o('tc.research_name.sheepInfusion'),
    f'item.{NS}.species_chicken': _o('tc.research_name.chickenInfusion'),
    f'item.{NS}.species_pig': _o('tc.research_name.pigInfusion'),
    f'item.{NS}.species_spider': _o('tc.research_name.sheederInfusion'),
    # H3-2
    f'research.{NS}.cat_infusion.title': _o('tc.research_name.catInfusion'),
    f'research.{NS}.cat_infusion.stage_0': _o('catInfusion1'),
    f'research.{NS}.cat_infusion.stage_1': _o('catInfusion2'),
    f'research.{NS}.cat_infusion.stage_2': _o('catInfusion3'),
    f'research.{NS}.dog_infusion.title': _o('tc.research_name.dogInfusion'),
    f'research.{NS}.dog_infusion.stage_0': _o('dogInfusion1'),
    f'research.{NS}.dog_infusion.stage_1': _o('dogInfusion2'),
    f'research.{NS}.dog_infusion.stage_2': _o('dogInfusion3'),
    f'research.{NS}.horse_infusion.title': _o('tc.research_name.horseInfusion'),
    f'research.{NS}.horse_infusion.stage_0': _o('horseInfusion2'),   # the original's first page (horseInfusion1 describes a flying horse that never existed)
    f'research.{NS}.horse_infusion.stage_1': _o('horseInfusion3'),
    f'research.{NS}.nightmare_infusion.title': _o('tc.research_name.nightmareInfusion'),
    f'research.{NS}.nightmare_infusion.stage_0': _o('nightmareInfusion1'),
    f'research.{NS}.nightmare_infusion.stage_1': _o('nightmareInfusion2'),
    f'item.{NS}.species_cat': _o('tc.research_name.catInfusion'),
    f'item.{NS}.species_wolf': _o('tc.research_name.dogInfusion'),
    f'item.{NS}.species_horse': _o('tc.research_name.horseInfusion'),
    f'entity.{NS}.ember': 'Ember',
}

for _id, _orig in {
    'chocolate_cow': 'ChocolateCow', 'chromatic_sheep': 'ChromaticSheep', 'self_shearing_sheep': 'SelfShearingSheep',
    'sheeder': 'Sheeder', 'scholar_chicken': 'ScholarChicken', 'gold_chicken': 'GoldChicken', 'ore_boar': 'OrePig',
    'taintfeeder': 'TaintEaterPig', 'guardian_panther': 'GuardianPanther', 'gravekeeper': 'Gravekeeper', 'familiar': 'Familiar',
    'seawolf': 'Seawolf', 'lunar_wolf': 'LunarWolf', 'nether_hound': 'NetherHound', 'endersteed': 'Endersteed', 'nightmare': 'NightmareTH',
}.items():
    _name = _o(f'entity.ThaumicHorizons.{_orig}.name')
    LANG[f'entity.{NS}.{_id}'] = _name
    LANG[f'item.{NS}.{_id}_spawn_egg'] = f'{_name} Spawn Egg'

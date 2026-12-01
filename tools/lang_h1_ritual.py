"""H1-4 (creature infusion) lang strings, merged into en_us.json by gen_lang.py. Original text (LGPL) comes from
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


_build = ('An infusion vat is a formed vat with a Modified Runic Matrix set on its lid. Pedestals ringing the vat, no more than eight '
          'blocks away, hold the ingredients of one infusion, one item to a pedestal, while the essentia is piped into the vat itself. '
          'A wand struck against the matrix begins the work. Skulls and other stabilizers, set in matching pairs round the vat, steady it.')

LANG = {
    f'block.{NS}.vat_matrix': _o('tile.ThaumicHorizons_modMatrix.name'),
    f'item.{NS}.vat_dummy': _o('item.infusion.name'),
    f'item.{NS}.infusion_quicksilver_limbs': _o('critterInfusions.quicksilver'),
    f'item.{NS}.infusion_thaumium_claws': _o('critterInfusions.thaumClaws'),
    f'item.{NS}.infusion_awakened_blood': _o('critterInfusions.awakeBlood'),
    f'item.{NS}.infusion_diamondflesh': _o('critterInfusions.diamondSkin'),
    f'item.{NS}.infusion_enderheart': _o('critterInfusions.enderHeart'),
    f'item.{NS}.infusion_shockskin': _o('critterInfusions.shockSkin'),
    f'item.{NS}.infusion_instilled_loyalty': _o('critterInfusions.instilledLoyalty'),
    f'item.{NS}.infusion_runic_hide': _o('critterInfusions.runicHide'),
    f'item.{NS}.infusion_eldritch_fangs': _o('critterInfusions.eldritchFangs'),
    f'item.{NS}.infusion_portability': _o('critterInfusions.portability'),
    f'mob_trait.{NS}.quicksilver_limbs': _o('critterInfusions.quicksilver'),
    f'mob_trait.{NS}.thaumium_claws': _o('critterInfusions.thaumClaws'),
    f'mob_trait.{NS}.awakened_blood': _o('critterInfusions.awakeBlood'),
    f'mob_trait.{NS}.diamondflesh': _o('critterInfusions.diamondSkin'),
    f'mob_trait.{NS}.enderheart': _o('critterInfusions.enderHeart'),
    f'mob_trait.{NS}.shockskin': _o('critterInfusions.shockSkin'),
    f'mob_trait.{NS}.instilled_loyalty': _o('critterInfusions.instilledLoyalty'),
    f'mob_trait.{NS}.runic_hide': _o('critterInfusions.runicHide'),
    f'mob_trait.{NS}.eldritch_fangs': _o('critterInfusions.eldritchFangs'),
    f'mob_trait.{NS}.portability': _o('critterInfusions.portability'),
    f'message.{NS}.start_sitting': _o('thaumichorizons.startSitting'),
    f'message.{NS}.stop_sitting': _o('thaumichorizons.stopSitting'),
    # research
    f'research.{NS}.infusion_vat.title': _o('tc.research_name.infusionVat'),
    f'research.{NS}.infusion_vat.stage_0': _o('infusionVat1'),
    f'research.{NS}.infusion_vat.stage_1': _build + '<BR>' + _o('infusionVat2') + '<BR>' + _o('infusionVat3'),
    f'research.{NS}.infusion_vat.addendum_0': _o('infusionVatClone'),
    f'research.{NS}.general_infusion.title': _o('tc.research_name.generalInfusion'),
    f'research.{NS}.general_infusion.stage_0': '<BR>'.join(_o(k) for k in ('generalInfusion1', 'generalInfusion2', 'generalInfusion3')),
    f'research.{NS}.general_infusion.stage_1': '<BR>'.join(_o(k) for k in ('generalInfusion4', 'generalInfusion5', 'generalInfusion6')),
    f'research.{NS}.instilled_loyalty.title': _o('tc.research_name.instilledLoyalty'),
    f'research.{NS}.instilled_loyalty.stage_0': _o('generalInfusion7'),
    f'research.{NS}.instilled_loyalty.stage_1': _o('generalInfusion7b'),
    f'research.{NS}.runic_creature.title': _o('tc.research_name.runicCreature'),
    f'research.{NS}.runic_creature.stage_0': _o('generalInfusion8'),
    f'research.{NS}.runic_creature.stage_1': 'The ingredients go on the pedestals round the vat, as for any other infusion.',
    f'research.{NS}.eldritch_fangs.title': _o('tc.research_name.eldritchFangs'),
    f'research.{NS}.eldritch_fangs.stage_0': _o('generalInfusion9'),
    f'research.{NS}.eldritch_fangs.stage_1': 'The ingredients go on the pedestals round the vat, as for any other infusion.',
    f'research.{NS}.portability.title': _o('tc.research_name.portability'),
    f'research.{NS}.portability.stage_0': _o('portability1'),
    f'research.{NS}.portability.stage_1': 'Strike the infused creature with a wand to jar it. The jar is the one the Containment focus makes.',
}

"""H1-3 (the Vat) lang strings, merged into en_us.json by gen_lang.py. Original text (LGPL) comes from tools/original/en_US.lang;
the aspect names TC4 used that Thaumaturge lacks are swapped as decided in J6 (Sano -> Victus with Alkimia, Fames -> Desiderium)."""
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


_p1 = (_o('healingVat1')
       .replace('§5Fames§0', '§5Desiderium§0')
       .replace('§5Sano§0 quickly restores health. It also nullifies most negative status effects.',
                '§5Victus§0 with §5Alkimia§0 quickly restores more health. It also nullifies most negative status effects.')
       .replace('§5Victus§0 restores lost health, albeit slowly.', '§5Victus§0 alone restores lost health, albeit slowly.'))
_p2 = _o('healingVat2')
_undead = ('Interestingly, your curative vat can also heal the undead. §5Mortuus§0 will restore health slowly, but '
           '§5Exanimis§0 is much more effective.')
_form = ('The vat is formed by striking it with a wand: a ring of Greatwood Planks, two rings of glass and a ring of Greatwood Planks, stacked 3x4x3 '
         'around two blocks of water and two Alchemical Constructs. The four planks at the centers of the bottom edges take essentia '
         'from pipes. Breaking any part of the vat reverts it to raw blocks.')

LANG = {
    f'block.{NS}.vat': _o('tile.ThaumicHorizons_vat.name'),
    f'block.{NS}.vat_solid': _o('tile.ThaumicHorizons_vatSolid.name'),
    f'block.{NS}.vat_interior': _o('tile.ThaumicHorizons_vat.name'),
    f'message.{NS}.vat_no_vis': 'Not enough vis in the wand.',
    f'research.{NS}.healing_vat.title': _o('tc.research_name.healingVat'),
    f'research.{NS}.healing_vat.stage_0': _p1,
    f'research.{NS}.healing_vat.stage_1': _form + '<BR>' + _p2 + '<BR>' + _undead,
}

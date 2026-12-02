#!/usr/bin/env python3
"""Run every generator (run from the module root: python tools/gen_all.py). Skeleton: the research category and lang.

Add new gen_hN_data.py generators below; they `from genlib import *`.
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

w(f'data/{NS}/thaumaturge/research_category/horizons.json', {
    'background': f'{NS}:textures/researchback.png',
    'overlay_background': f'{T}:textures/gui/gui_research_back_over.png',
    'icon': f'{NS}:textures/misc/vat.png',
    'index': 21,
    'required_research': f'{T}:base_auromancy',
    'formula': [
        {'aspect': f'{T}:victus', 'amount': 20},
        {'aspect': f'{T}:humanus', 'amount': 10},
        {'aspect': f'{T}:praecantatio', 'amount': 10},
        {'aspect': f'{T}:instrumentum', 'amount': 5},
    ],
})

# Corpus fallback: Horizons uses Forbidden Magic's forbiddenmagic:corpus (TC4 FLESH) but does not require FM. Without FM a
# built-in datapack (THCorpusFallback) defines the aspect. It can't sit at data/forbiddenmagic/ in our own jar: datapacks
# override by path and it would shadow FM's. Same definition as FM's, texture shipped by us.
FALLBACK = 'packs/corpus_fallback'
w(f'{FALLBACK}/pack.mcmeta', {'pack': {'pack_format': 48, 'description': 'Thaumic Horizons: corpus aspect without Forbidden Magic'}})
w(f'{FALLBACK}/data/forbiddenmagic/thaumaturge/aspect/corpus.json', {
    'tag': 'corpus', 'color': 15615885, 'components': [f'{T}:mortuus', f'{T}:bestia'], 'blend': 771,
    'texture': f'{NS}:textures/aspects/corpus.png'})
import shutil
_icon = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'forbidden-magic-thaumaturge', 'src', 'main',
                     'resources', 'assets', 'forbiddenmagic', 'textures', 'aspects', 'corpus.png')
if os.path.exists(_icon):
    os.makedirs(os.path.join(A, 'textures', 'aspects'), exist_ok=True)
    shutil.copyfile(_icon, os.path.join(A, 'textures', 'aspects', 'corpus.png'))

import subprocess
HERE = os.path.dirname(os.path.abspath(__file__))
for name in ['gen_h1_data.py', 'gen_h1_blood.py', 'gen_h1_jar.py', 'gen_h2_souls.py', 'gen_h1_vat.py', 'gen_h1_vat_look.py', 'gen_h1_ritual.py', 'gen_h4_self.py', 'gen_h9_tenancy.py', 'gen_h3_species.py', 'gen_h5_tools.py', 'gen_h5_lenses.py', 'gen_h6_machines.py', 'gen_h7_rift.py', 'gen_h7_recombinator.py', 'gen_h7_plane.py', 'gen_h7_blocks.py', 'gen_h7_clouds.py', 'gen_h7_wisp.py', 'gen_h7_gate.py', 'gen_h7_craft.py', 'gen_h7_cluster.py', 'gen_h7_voidling_skin.py', 'gen_h8_small.py','gen_art_redraw.py', 'gen_lang.py', 'lang_h1_blood.py', 'lang_h1_jar.py', 'lang_h2_souls.py', 'gen_h2_golem.py', 'lang_h2_golem.py', 'lang_h4_self.py', 'lang_h9_tenancy.py', 'lang_h5_tools.py', 'lang_h5_lenses.py', 'lang_h6_machines.py', 'lang_h7_rift.py', 'lang_h7_recombinator.py', 'lang_h7_plane.py', 'lang_h7_blocks.py', 'lang_h7_clouds.py', 'lang_h7_wisp.py', 'lang_h7_gate.py', 'lang_h7_craft.py', 'lang_h8_small.py']:
    print('==', name, flush=True)
    rc = subprocess.run([sys.executable, '-I', os.path.join(HERE, name)]).returncode
    if rc != 0:
        sys.exit(f'{name} failed with exit code {rc}')
print('horizons generators done')

"""H9 creed entry (what stays in Horizons after the tenancy split, lq-112): the hidden `tenancy_creed` research entry. The rest of the
Second Tenancy (hub, ranks, hints, Signing recipes, conditioning) moved to Interstice. Run from the module root via gen_all.py
(never alone). Text is in lang_h9_tenancy.py.

The creed stands under self_infusion (column 21, row 2), hidden; only Interstice's Tenancy completes it."""
import sys, os
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

H = f'{NS}:'
ICON = f'{NS}:textures/item/human_infusion.png'   # the self-infusion icon, for now

# PROVISIONAL(h9-rank-research): aspects and complexity copied from self_infusion until the rank research is designed
RANK_NOTES = [('humanus', 6), ('praecantatio', 6), ('fabrico', 6)]
RANK_COMPLEXITY = 3

# hidden, granted only by Interstice's Tenancy: one page, no stage 1
entry('tenancy_creed', 21, 2, ICON, [f'{H}self_infusion'], RANK_NOTES, [], meta=['hidden'], complexity=RANK_COMPLEXITY, stages=1)
print('horizons tenancy research done')

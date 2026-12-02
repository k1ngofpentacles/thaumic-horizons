"""H9-1a (the Second Tenancy): the hub research, three rank entries and the hidden creed entry. Run from the module root via
gen_all.py (never alone). Text is in lang_h9_tenancy.py.

Grid: the Horizons tab uses columns up to 20 (column 21 and right are free, design horizons-schools section 6), so the hub sits in
column 21 at row 1, parent self_infusion; the ranks run down column 22 beside it, each under the one above; the creed is hidden
under the hub."""
import sys, os
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

H = f'{NS}:'
ICON = f'{NS}:textures/item/human_infusion.png'   # the self-infusion icon, for now

# PROVISIONAL(h9-rank-research): aspects and complexity copied from self_infusion until the rank research is designed
RANK_NOTES = [('humanus', 6), ('praecantatio', 6), ('fabrico', 6)]
RANK_COMPLEXITY = 3

entry('second_tenancy', 21, 1, ICON, [f'{H}self_infusion'], RANK_NOTES, [], complexity=RANK_COMPLEXITY)
entry('tenancy_lodger', 22, 1, ICON, [f'{H}second_tenancy'], RANK_NOTES, [], complexity=RANK_COMPLEXITY)
entry('tenancy_tenant', 22, 2, ICON, [f'{H}tenancy_lodger'], RANK_NOTES, [], complexity=RANK_COMPLEXITY)
entry('tenancy_keyholder', 22, 3, ICON, [f'{H}tenancy_tenant'], RANK_NOTES, [], complexity=RANK_COMPLEXITY)
# hidden, granted only by code (Tenancy.meetCreedLine): one page, no stage 1
entry('tenancy_creed', 21, 2, ICON, [f'{H}second_tenancy'], RANK_NOTES, [], meta=['hidden'], complexity=RANK_COMPLEXITY, stages=1)

# ---------------------------------------------------------------- the seven hint entries (H9-2b), hidden, granted only by code
# (Tenancy.teach / teachDeath). Column 23 is free (the ranks run down column 22), rows 1-7 in this order.
HINTS = ['struck_mid_dodge', 'tainted_warded', 'staggered_by_boss', 'full_tumor', 'died_staggered', 'died_taint', 'died_eldritch']
for row, hint in enumerate(HINTS, start=1):
    entry(f'tenancy_hint_{hint}', 23, row, ICON, [f'{H}second_tenancy'], RANK_NOTES, [], meta=['hidden'], complexity=RANK_COMPLEXITY, stages=1)
# Tenant (rank 2) reads any one of the four encounter hints; Keyholder (rank 3) reads the cause of the first qualifying death after
# Tenant, which must be one of the four death hints (full tumor is on both lists). Tenancy.hintMet.
SIGNING_HINTS = {
    2: ['struck_mid_dodge', 'tainted_warded', 'staggered_by_boss', 'full_tumor'],
    3: ['full_tumor', 'died_staggered', 'died_taint', 'died_eldritch'],
}

# ---------------------------------------------------------------- the Signing recipes (H9-1b), read only by the vat
# rank: (research entry, components, aspects, conditioning min)
# PROVISIONAL(h9-signing-cost): components and aspects are on the scale of the self-infusion recipes until the user sets the price
# PROVISIONAL(h9-rank-conditioning): the two conditioning minimums are for the pack sweep; the mode `any` is the user's answer (H3)
SIGNING = {
    2: ('tenant', 'tenancy_tenant',
        [it('quicksilver'), it('ingot_void'), it('minecraft:diamond'), it('quicksilver'), it('ingot_void')],
        [('humanus', 48), ('praecantatio', 32), ('ordo', 32)], 0.33),
    3: ('keyholder', 'tenancy_keyholder',
        [it('minecraft:nether_star'), it('minecraft:diamond_block'), it('ingot_void'), it('quicksilver'), it('ingot_void'), it('quicksilver')],
        [('humanus', 96), ('praecantatio', 64), ('ordo', 64), ('vinculum', 32)], 0.66),
}
for rank, (name, research, comps, asp_pairs, cmin) in SIGNING.items():
    w(f'data/{NS}/recipe/signing/{name}.json', {
        'type': f'{NS}:signing', 'rank': rank, 'components': comps, 'aspects': aspects(asp_pairs),
        'research': f'{NS}:{research}', 'hints': [f'{NS}:tenancy_hint_{h}' for h in SIGNING_HINTS[rank]],
        'conditioning': {'mode': 'any', 'min': cmin}})

# ---------------------------------------------------------------- the conditioning rules (H9-2a), read by a reload listener
# PROVISIONAL(h9-conditioning-gain): gain per training action and the cap per branch per fight
# PROVISIONAL(h9-conditioning-decay): grace, daily decay and the floor (design H6 is open); floor is half_peak | zero | none (none = no decay)
w(f'data/{NS}/tenancy/conditioning.json', {
    'gain': 0.01, 'fight_cap': 0.05,
    'grace_days': 3, 'decay_per_day': 0.02, 'floor': 'half_peak'})
print('horizons tenancy research done')

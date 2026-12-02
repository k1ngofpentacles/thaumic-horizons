"""H9-1a (the Second Tenancy) lang: hub notes, rank entries, creed page, the vat's four joining messages. Read-modify-write of
en_us.json, so it runs after gen_lang.py (via gen_all.py). Port-only text (the council's lore voice). Run from the module root."""
import json
NS = 'thaumichorizons'
PATH = f'src/main/resources/assets/{NS}/lang/en_us.json'
L = json.load(open(PATH, encoding='utf-8'))

CREED = [
    'The body is let, not owned. The soul is the tenant; the husk is the house.',
    'A tenant pays rent in effort, keeps the house sound, and may alter it.',
    'Rent is always paid. What you borrow now, you return later.',
    'Death ends a lease. It does not end the tenant.',
    'Every alteration is entered in the soul\'s ledger, and the ledger is called warp.',
    'Each column is paid in its own coin.',
]

R = {
    'second_tenancy': ('The Second Tenancy', [
        'The notes are in a careful hand and are not signed. A former tenant wrote them for whoever is let the same house. They name '
        'a school, the Second Tenancy, and say at once that it is no order. It has no keep and no members.<BR>Its sigil is a key. '
        'The bow is a closed ring of quicksilver and the bit is cut as a tiny house. A thin ledger line crosses the shaft and breaks '
        'where it meets the bit.<BR>' + CREED[0] + '<BR>' + CREED[1],
        'The rest of the creed is not in these notes.']),
    'tenancy_lodger': ('Lodger', [
        'A Lodger is tuned up to a third of the way along a path and may seat Fittings up to three.',
        'Rank belongs to the school, not to a path, and it is sealed at the vat in a Signing.']),
    'tenancy_tenant': ('Tenant', [
        'A Tenant is tuned up to two thirds of the way along a path and may seat Fittings up to eight.',
        'Rank belongs to the school, not to a path, and it is sealed at the vat in a Signing.']),
    'tenancy_keyholder': ('Keyholder', [
        'A Keyholder is tuned the full way along a path and may seat Fittings nine to twelve, and the capstones.',
        'Rank belongs to the school, not to a path, and it is sealed at the vat in a Signing.']),
    'tenancy_creed': ('The Creed', ['<BR>'.join(CREED)]),
    # H9-2b: the seven hint entries, opened by code when the thing happens. Titles are provisional (lore lint lq-45). Each page says
    # what happened and what the school makes of it.
    'tenancy_hint_struck_mid_dodge': ('Caught Mid-Step', [
        'You have been struck again and again just as you moved out of the way of a blow. A dodge begun too late is only a step '
        'taken in the wrong place. The school marks the lesson, and a Tenant is asked to have learned it.']),
    'tenancy_hint_tainted_warded': ('Taint at the Door', [
        'Taint has reached you while the Silverwood Heart stood between you and it. The Heart turned the harm aside. The school '
        'takes a ward that has been tried for a ward worth the name, and a Tenant is asked to have seen it tried.']),
    'tenancy_hint_staggered_by_boss': ('Beaten Off Balance', [
        'A thing far above your weight has knocked you off your feet. The school calls this a lesson in size. A Tenant is asked to '
        'know what the house cannot bear, and you have been shown.']),
    'tenancy_hint_full_tumor': ('A Full Ledger', [
        'You have died with the warped tumor holding all the warp it could. The ledger was full, and the rent came due in the body. '
        'The school reads this as a lesson in what is owed. A Tenant is asked for it, and it counts toward a Keyholder as well, '
        'but only if it happens again once you hold the lease.']),
    'tenancy_hint_died_staggered': ('Down Before the Blow', [
        'You have died while staggered, with an enemy close enough to finish the work. The school reads this as a lesson in what an '
        'open guard costs. It counts toward a Keyholder, but only if it happens once you are a Tenant.']),
    'tenancy_hint_died_taint': ('Taken by the Taint', [
        'You have died of taint, whether it struck or ate its way through you. The school reads this as a lesson in what the '
        'ledger is made of. It counts toward a Keyholder, but only if it happens once you are a Tenant.']),
    'tenancy_hint_died_eldritch': ('Taken by the Eldritch', [
        'You have died to the eldritch, to a tentacle or a spell that was never meant for a body. The school reads this as a lesson '
        'in what lies outside the house. It counts toward a Keyholder, but only if it happens once you are a Tenant.']),
}
for rid, (title, stages) in R.items():
    L[f'research.{NS}.{rid}.title'] = title
    for i, text in enumerate(stages):
        L[f'research.{NS}.{rid}.stage_{i}'] = text
for i in range(5):   # lines 1-4 at joining, line 5 at the first Ledger surge (H9-2a)
    L[f'message.{NS}.tenancy.creed.{i + 1}'] = CREED[i]

# H9-1b: the Signing's refusals and seals (system messages)
MISSING = {
    'joined': 'The vat has no lease of yours on file. You have not been let a body here.',
    'research': 'You have not worked out what this rank asks of you.',
    'hint': 'Nothing in your history has yet shown the school you are fit for it.',
    'conditioning': 'The path under your feet is not worn deep enough.',
}
for k, v in MISSING.items():
    L[f'message.{NS}.signing.missing.{k}'] = v
L[f'message.{NS}.signing.sealed.2'] = 'The Signing holds. You are a Tenant, and the lease is entered in your name.'
L[f'message.{NS}.signing.sealed.3'] = 'The Signing holds. You are a Keyholder, and the house will open to you.'

with open(PATH, 'w', encoding='utf-8') as f:
    json.dump(L, f, indent=2, ensure_ascii=False); f.write('\n')
print('horizons tenancy lang done')

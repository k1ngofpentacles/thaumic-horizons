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
}
for rid, (title, stages) in R.items():
    L[f'research.{NS}.{rid}.title'] = title
    for i, text in enumerate(stages):
        L[f'research.{NS}.{rid}.stage_{i}'] = text
for i in range(4):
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

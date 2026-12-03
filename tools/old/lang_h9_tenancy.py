"""H9 creed lang (what stays in Horizons after the tenancy split, lq-112): the creed page and the five creed chat lines. Read-modify-write
of en_us.json, so it runs after gen_lang.py (via gen_all.py). Port-only text (the council's lore voice). Run from the module root."""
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
    'tenancy_creed': ('The Creed', ['<BR>'.join(CREED)]),
}
for rid, (title, stages) in R.items():
    L[f'research.{NS}.{rid}.title'] = title
    for i, text in enumerate(stages):
        L[f'research.{NS}.{rid}.stage_{i}'] = text
for i in range(5):   # lines 1-4 at joining, line 5 at the first Ledger surge
    L[f'message.{NS}.tenancy.creed.{i + 1}'] = CREED[i]

with open(PATH, 'w', encoding='utf-8') as f:
    json.dump(L, f, indent=2, ensure_ascii=False); f.write('\n')
print('horizons tenancy lang done')

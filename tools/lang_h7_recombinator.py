"""H7-6 lang: the Teleological Recombinator and its research entry. Read-modify-write of en_us.json (runs after gen_lang.py via gen_all.py).
Original text through o(); the third page's cipher image (the original's IMG tag) is not shown by the host book, so only its text is kept.
Run from the module root."""
import json, re
NS = 'thaumichorizons'
PATH = f'src/main/resources/assets/{NS}/lang/en_us.json'
old = {}
for line in open('tools/original/en_US.lang', encoding='utf-8'):
    line = line.rstrip('\r\n')
    if '=' in line and not line.startswith('#'):
        k, v = line.split('=', 1); old[k.strip()] = v
def o(k): return old[k]
L = json.load(open(PATH, encoding='utf-8'))

third = re.sub(r'<IMG>.*?</IMG>', '', o('recombinator3'))
L[f'research.{NS}.recombinator.title'] = o('tc.research_name.recombinator')
L[f'research.{NS}.recombinator.stage_0'] = o('recombinator1')
L[f'research.{NS}.recombinator.stage_1'] = o('recombinator2') + '<BR>It makes one attempt a second once it has warmed up for about two and a half seconds, and it will not work on an energized node.'
L[f'research.{NS}.recombinator.stage_2'] = third
L[f'block.{NS}.recombinator'] = o('tile.ThaumicHorizons_recombinator.name')

with open(PATH, 'w', encoding='utf-8') as f:
    json.dump(L, f, indent=2, ensure_ascii=False); f.write('\n')
print('horizons recombinator lang done')

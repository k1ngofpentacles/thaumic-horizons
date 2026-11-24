"""H7-1b lang: wisp essence. Read-modify-write of en_us.json (runs after gen_lang.py via gen_all.py). The name is the original's
("Ethereal Essence", TC4 item.ItemWispEssence.name), with the aspect added as the essentia crystal does. Run from the module root."""
import json
NS = 'thaumichorizons'
PATH = f'src/main/resources/assets/{NS}/lang/en_us.json'
L = json.load(open(PATH, encoding='utf-8'))
L[f'item.{NS}.wisp_essence'] = 'Ethereal Essence (%s)'
L[f'item.{NS}.wisp_essence.unknown'] = 'Ethereal Essence'
with open(PATH, 'w', encoding='utf-8') as f:
    json.dump(L, f, indent=2, ensure_ascii=False); f.write('\n')
print('horizons wisp lang done')

"""H1-3 (the Vat): research entries healing_vat and incarnation_vat (original grid cells), block states, models, original art.
Run from the module root (via gen_all.py, after gen_h1_data.py: it takes over the stub incarnation_vat entry)."""
import sys, os
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from genlib import *

# ---------------------------------------------------------------- research (original cells: healingVat 8,0; incarnationVat 10,1)
# Parents: essentia_injection (Blood Alchemy, lane A's entry, in this tree since the H1-2 sync) and flesh_leather, as the original.
entry('healing_vat', 8, 0, f'{NS}:textures/misc/vat.png', [f'{NS}:essentia_injection', f'{NS}:flesh_leather'],
      [('victus', 6), ('machina', 2), ('aqua', 2)], complexity=3)
entry('incarnation_vat', 10, 1, 'minecraft:brewing_stand', [f'{NS}:healing_vat'],
      [('victus', 3), ('fabrico', 3), ('bestia', 3), ('machina', 2)], [f'{NS}:crucible/nutrients'], meta=['hidden'], complexity=2)

print('H1-3 vat research done (blocks and art: gen_h1_vat_look.py)')

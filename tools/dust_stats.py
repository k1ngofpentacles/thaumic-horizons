import os, sys
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, '..', '..', '..', 'tools', 'art-style'))
from pngio import read_png
with open(os.path.join(HERE, '..', 'src', 'main', 'resources', 'assets', 'thaumichorizons', 'textures', 'block', 'dust.png'), 'rb') as f:
    px = read_png(f.read())[2]
m = [sum(p[i] for p in px) // 256 for i in range(3)]
print('mean #%02x%02x%02x' % tuple(m), 'min', min(px, key=sum)[:3], 'max', max(px, key=sum)[:3], 'distinct', len(set(px)))

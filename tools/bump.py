"""Erhöht die Inhaltsversion um 1 und baut app/ neu. Bricht ab, wenn die Rezepte fehlerhaft sind."""
import re, subprocess, sys
sys.path.insert(0, 'tools')
from rezepte import lade
lade()
p = 'web/index.html'; s = open(p, encoding='utf-8').read()
v = int(re.search(r'name="ww-version" content="(\d+)"', s).group(1)) + 1
s = re.sub(r'(name="ww-version" content=")\d+', lambda m: m.group(1) + str(v), s, count=1)
open(p, 'w', encoding='utf-8').write(s)
subprocess.run([sys.executable, 'make_page.py'], check=True)
print('Neue Inhaltsversion', v)

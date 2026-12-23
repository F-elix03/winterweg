"""Prüft data/rezepte.json und liefert die Fassung für die App. Wird von make_page.py benutzt."""
import json, re, sys
def lade():
    food = {}
    bls = {l.split('|')[0]: l.split('|') for l in open('data/bls.txt', encoding='utf-8')}
    for l in open('data/alltag.txt', encoding='utf-8').read().split('\n'):
        n, c, g, u = l.split('|')
        k, p = (float(x) for x in c[1:].split(':')) if c[0] == '-' else (float(bls[c][2]), float(bls[c][3] or 0))
        food[n] = (c, k, p)
    def tags(c):  # Ausschlüsse ergeben sich aus dem BLS-Schlüssel
        r = {'M': 'm', 'T': 'i', 'V': 'f', 'U': 'f', 'W': 'f'}.get(c[0], '')
        if c[:2] == 'E1' or c[:3] == 'Y72' or c[:3] == 'Y73': r += 'e'
        if c[:2] in ('H1', 'H2') and c[:4] != 'H154' or c == '_5': r += 'n'
        if c[:2] in ('H7', 'H8', 'H9') or c[:2] in ('G7',): r += 'h'
        if c == 'Y771510': r += 'm'
        if c in ('Y562032', 'Y583212', 'Y332132', 'Y036122', 'Y134022', 'Y352212', 'Y021312', 'Y038213'): r += 'f'
        return r
    R = json.load(open('data/rezepte.json', encoding='utf-8')); ids, namen, fehler = set(), set(), []
    for r in R:
        w = r.get('id', '?')
        def f(t): fehler.append(f"{w} {r.get('n')}: {t}")
        if not re.fullmatch(r'r\d{2,4}', w) or w in ids: f('id fehlt, falsch oder doppelt')
        ids.add(w)
        if r['n'].lower() in namen: f('Name doppelt')
        namen.add(r['n'].lower())
        if not re.fullmatch(r'\d{4}-\d\d-\d\d', r['d']): f('Datum falsch')
        if r['m'] not in ('0', '12', '3', '012', '03'): f('Mahlzeit m muss 0, 12, 3, 012 oder 03 sein')
        if not 1 <= r['min'] <= 90 or not 1 <= len(r['a']) <= 7 or len(r['n']) > 60: f('Zeit, Schritte oder Namenslänge')
        if any(not s or len(s) > 220 for s in r['a']): f('Schritt leer oder zu lang')
        if re.search(r'[<>]', json.dumps(r, ensure_ascii=False)): f('keine spitzen Klammern')
        fehlt = [n for n, g in r['z'] if n not in food]
        if fehlt: f('unbekannte Zutaten ' + ', '.join(fehlt)); continue
        if any(not 1 <= g <= 600 for n, g in r['z']): f('Menge außerhalb 1 bis 600 g')
        r['t'] = ''.join(sorted(set(''.join(tags(food[n][0]) for n, g in r['z']))))
        r['k'] = round(sum(food[n][1] * g / 100 for n, g in r['z'])); r['p'] = round(sum(food[n][2] * g / 100 for n, g in r['z']))
        lo, hi = (100, 350) if r['m'] == '3' else (250, 600) if r['m'] == '0' else (350, 800)
        if not lo <= r['k'] <= hi: f(f"{r['k']} kcal liegen außerhalb von {lo} bis {hi}")
    if fehler: sys.exit('Rezepte fehlerhaft:\n' + '\n'.join(fehler))
    return R
if __name__ == '__main__':
    for r in lade(): print(r['id'], r['n'], '|', r['k'], 'kcal', r['p'], 'g Eiweiß |', r['t'])

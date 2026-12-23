"""Erzeugt data/bls.txt und data/alltag.txt aus der Original-Excel-Datei des BLS 4.0.
Aufruf: python3 tools/make_bls.py BLS_4_0_Daten_2025_DE.xlsx   (Download: https://www.blsdb.de/download)
Änderungen am Original: Auswahl von 15 Nährstoffen, Rundung auf 3 gültige Stellen, Werte unter der Nachweisgrenze
und Spuren als 0, dazu einfache Mischungen aus BLS-Lebensmitteln (Codes mit _)."""
import sys, openpyxl
N = ['ENERCC','PROT625','FIBT','FE','MG','CA','K','ZN','ID','FOL','VITB12','VITC','VITD','CHO','FAT']
ws = openpyxl.load_workbook(sys.argv[1], read_only=True).worksheets[0]
it = ws.iter_rows(values_only=True); head = [str(h) for h in next(it)]
col = [next(i for i, h in enumerate(head) if h.split(' ')[0] == n) for n in N]
def v(x):
    if isinstance(x, (int, float)): return float(x)
    return 0.0 if x and (str(x) == 'TR' or 'LO' in str(x)) else None
D = {r[0]: (str(r[1]).replace('|', '/').strip(), [v(r[i]) for i in col]) for r in it if r[0]}
assert len(D) == 7140, len(D)
f = lambda x: '' if x is None else ('%.3g' % x if x < 1000 else '%d' % round(x)).replace('e+03', '000')
A = '''Haferflocken|C133000|50|Portion
Müsli, ungesüßt|C512300|50|Portion
Knuspermüsli|C514200|50|Portion
Cornflakes|C515400|40|Portion
Vollkornbrot|B101000|50|Scheibe
Mischbrot|B271000|45|Scheibe
Toastbrot|B314000|25|Scheibe
Brötchen|B511000|55|Stück
Vollkornbrötchen|B401000|65|Stück
Laugenbrezel|B723000|80|Stück
Croissant|D771600|60|Stück
Knäckebrot|B6A2100|12|Scheibe
Butter|Q630000|10|Teelöffel
Margarine|Q400000|10|Teelöffel
Olivenöl|Q120000|10|Esslöffel
Rapsöl|Q180000|10|Esslöffel
Marmelade|S132000|20|Esslöffel
Honig|S120000|15|Esslöffel
Nuss-Nougat-Creme|S145000|20|Esslöffel
Erdnussmus|H110800|20|Esslöffel
Ei, gekocht|E111132|55|Stück
Rührei|Y720143|120|Portion
Omelett mit Gemüse|Y733242|180|Portion
Skyr|M710100|150|Portion
Magerquark|M713100|150|Portion
Kräuterquark|Y771510|100|Portion
Naturjoghurt 1,5 %|M141200|150|Portion
Naturjoghurt 3,5 %|M141300|150|Portion
Fruchtjoghurt|M241200|150|Becher
Hüttenkäse|M711300|100|Portion
Gouda|M402600|30|Scheibe
Mozzarella|M032100|60|halbe Kugel
Feta|M012200|50|Portion
Frischkäse|M710800|20|Portion
Milch 1,5 %|M111200|200|Glas
Milch 3,5 %|M111300|200|Glas
Haferdrink|C660000|200|Glas
Kochschinken|W424000|20|Scheibe
Salami|W140000|10|Scheibe
Leberwurst|W327000|25|Portion
Hähnchenbrust, gebraten|Y562032|150|Portion
Putenschnitzel, natur|Y583212|150|Portion
Schnitzel, paniert|Y332132|170|Stück
Hackfleisch gemischt, gebraten|U050182|100|Portion
Rindersteak|Y134022|180|Portion
Schweinebraten|Y352212|150|Portion
Bratwurst|Y021312|120|Stück
Leberkäse|W256162|120|Scheibe
Wiener Würstchen|W211200|50|Stück
Frikadelle|Y036122|100|Stück
Gans, gebraten|V474162|150|Portion
Lachs, gegart|T410062|125|Filet
Thunfisch im eigenen Saft|T121902|130|Dose
Fischstäbchen|T930162|30|Stück
Tofu, natur|H861000|100|Portion
Linsen, gekocht|H730132|150|Portion
Kidneybohnen|H742902|125|halbe Dose
Kichererbsen|G770432|125|halbe Dose
Mais|G570902|70|Portion
Kartoffeln, gekocht|K110132|200|Portion
Ofenkartoffeln|X6A3030|250|Portion
Bratkartoffeln|X651043|200|Portion
Kartoffelpüree|X639012|200|Portion
Pommes|X654042|150|Portion
Klöße|X677042|100|Stück
Spätzle, gekocht|E438032|200|Portion
Reis, gekocht|C359032|180|Portion
Nudeln, gekocht|E401032|200|Portion
Vollkornnudeln, gekocht|E500032|200|Portion
Tomatensoße|X331353|150|Portion
Bolognesesoße|Y038213|150|Portion
Brokkoli|G312132|150|Portion
Karotte|G620100|80|Stück
Paprika|G543100|150|Stück
Gurke|G520100|150|Portion
Tomate|G561100|80|Stück
Blattsalat ohne Dressing|G105100|80|Portion
Joghurt-Dressing|X357340|30|Portion
Gemüsepfanne ohne Soße|_1=G312132:1+G620132:1+G543032:1|250|Portion
Rotkohl|X537063|150|Portion
Sauerkraut|X530353|150|Portion
Linsensuppe|X462513|400|Teller
Chili mit Bohnen und Mais|X4A8000|400|Teller
Chili con Carne|X469753|400|Teller
Gemüsesuppe|X416713|350|Teller
Hähnchen-Gemüse-Pfanne mit Reis|_2=Y562032:120+G312132:50+G620132:50+G543032:50+C359032:170+Q180000:10|450|Teller
Nudeln mit Tomatensoße und Thunfisch|_3=E500032:200+X331353:130+T121902:70|400|Teller
Lasagne|X730033|350|Portion
Pizza Margherita|X912033|350|ganze Pizza
Pizza Salami|X914133|350|ganze Pizza
Döner im Brot|Y921062|400|Stück
Burger|Y911060|200|Stück
Apfel|F110100|150|Stück
Banane|F503100|120|Stück
Orange|F603100|150|Stück
Mandarine|F606100|60|Stück
Beeren|_4=F301100:1+F302100:1+F304100:1|100|Portion
Trauben|F310100|100|Portion
Nüsse|_5=H120100:1+H130100:1+H210100:1+H170100:1|25|Handvoll
Chips|K280100|30|Schale
Salzstangen|D064000|30|Portion
Popcorn, süß|C519000|30|Portion
Vollmilchschokolade|S539900|20|Riegel
Dunkle Schokolade|S560000|20|2 Stück
Gummibärchen|S361000|25|Handvoll
Plätzchen|D790700|10|Stück
Lebkuchen|D650500|40|Stück
Stollen|D463100|60|Scheibe
Kuchen|D422600|100|Stück
Eis|S241000|60|Kugel
Wasser|N110000|250|Glas
Tee, ungesüßt|N720100|250|Tasse
Kaffee, schwarz|N410100|200|Tasse
Cappuccino|N414000|200|Tasse
Cola oder Limo|N330000|330|Dose
Cola Zero|N311000|330|Dose
Apfelschorle|_6=F110600:1+N110000:1|300|Glas
Orangensaft|F603600|200|Glas
Bier|P163000|500|Flasche
Bier, alkoholfrei|P163100|500|Flasche
Wein|P2A3000|200|Glas
Glühwein|P281000|200|Tasse
Zwiebel|G480100|80|Stück
Frühlingszwiebel|G482100|20|Stück
Knoblauch|G490100|4|Zehe
Spinat|G211100|150|Portion
Zucchini|G582100|200|Stück
Aubergine|G510100|250|Stück
Champignons|K701100|125|Portion
Blumenkohl|G311100|200|Portion
Lauch|G470100|150|Stange
Kürbis, Hokkaido|G581000|250|Portion
Erbsen, tiefgekühlt|G760200|100|Portion
Grüne Bohnen|G710100|150|Portion
Brokkoli, roh|G312100|200|Portion
Rucola|G130100|40|Handvoll
Petersilie|G250100|10|Esslöffel
Ingwer|R211200|10|Stück
Avocado|F502100|100|halbe Frucht
Birne|F130100|160|Stück
Kiwi|F514100|75|Stück
Zitronensaft|F601600|15|Esslöffel
Dosentomaten|G568900|200|halbe Dose
Tomatenmark|R160000|15|Esslöffel
Gemüsebrühe|X416243|250|Tasse
Kokosmilch|H154000|50|Portion
Sojasoße|R143000|15|Esslöffel
Senf|R132000|10|Teelöffel
Balsamico|R125000|10|Esslöffel
Parmesan|M306400|15|Portion
Räucherlachs|T410600|50|Portion
Seelachsfilet, roh|T207100|150|Filet
Lachsfilet, roh|T410100|125|Filet
Hähnchenbrust, roh|V416100|150|Portion
Rinderhackfleisch, roh|U010100|125|Portion
Ei, roh|E111100|55|Stück
Kartoffeln, roh|K110100|250|Portion
Reis, trocken|C359000|65|Portion
Vollkornnudeln, trocken|E510000|80|Portion
Couscous, trocken|C119200|60|Portion
Bulgur, trocken|C119100|60|Portion
Rote Linsen, trocken|H730000|70|Portion
Dinkelvollkornmehl|C235000|50|Portion
Leinsamen, geschrotet|H410400|10|Esslöffel
Chiasamen|H480100|10|Esslöffel
Kürbiskerne|H310100|10|Esslöffel
Oliven|H510802|20|Portion
Fladenbrot|B782100|80|Stück
Hummus|H960000|40|Portion
Kakaopulver|S713000|5|Teelöffel
Proteinriegel|-360:32|50|Riegel
Proteinpulver|-385:78|30|Portion'''.split('\n')
out, mix = [], []
for l in A:
    n, c, g, u = l.split('|')
    if c[0] == '_':
        k, r = c.split('='); p = [(x.split(':')[0], float(x.split(':')[1])) for x in r.split('+')]; t = sum(w for _, w in p)
        vals = [None if any(D[q][1][i] is None for q, _ in p) else sum(D[q][1][i] * w for q, w in p) / t for i in range(len(N))]
        mix.append('|'.join([k, n] + [f(x) for x in vals])); c = k; print(n, [f(x) for x in vals])
    elif c[0] != '-': print('%-32s %-60s %s' % (n, D[c][0][:60], f(D[c][1][0])))
    out.append('|'.join([n, c, g, u]))
open('data/alltag.txt', 'w', encoding='utf-8').write('\n'.join(out))
open('data/bls.txt', 'w', encoding='utf-8').write('\n'.join(mix + ['|'.join([c, n] + [f(x) for x in vals]) for c, (n, vals) in D.items()]))

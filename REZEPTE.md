# Neue Rezepte ergänzen

Rezepte stehen in `data/rezepte.json`. Felder:

- `id`: `r` und fortlaufende Nummer (nächste freie, nie wiederverwenden)
- `d`: Datum der Aufnahme, `JJJJ-MM-TT` (die App zeigt 10 Tage lang „Neu“)
- `m`: Mahlzeit: `0` Frühstück, `12` Mittag und Abend, `3` Snack
- `n`: Name, höchstens 60 Zeichen, nicht doppelt
- `min`: Zubereitungszeit in Minuten
- `z`: Zutaten für **eine** Portion als `["Name", Gramm]`, Hauptzutat zuerst. Namen exakt wie in Spalte 1 von `data/alltag.txt`. Gewürze ohne Kalorien gehören nur in die Schritte.
- `a`: 2 bis 5 kurze Schritte in eigenen Worten

Regeln: selbst formulieren, nichts von Webseiten oder aus Kochbüchern abschreiben. Einfach, höchstens 40 Minuten, sättigend, mit Eiweiß und Gemüse oder Obst.
Geflügel, Hackfleisch und Fisch immer ganz durchgaren und das im Schritt sagen. Saisonale Zutaten bevorzugen, nicht mehrfach dieselbe Hauptzutat.
Keine Aussagen zu Abnehmen, Heilung oder „erlaubten“ Lebensmitteln.

Danach:

```sh
python3 tools/rezepte.py   # prüft Zutaten, Mengen und Kalorien
python3 tools/bump.py      # erhöht die Version und baut app/ neu
```

Nur `data/rezepte.json`, `web/index.html` (Versionsnummer) sowie `app/` und `assets/` dürfen sich ändern.

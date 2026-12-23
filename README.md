# Winterweg

Ziele-App für gesunde Gewohnheiten. `web/index.html` ist die Quelle der Seite, `app/` die ausgelieferte Fassung.
Die Android-App lädt beim Öffnen `app/version.json` und bei höherer Version `app/index.html`.

Neue Version: `ww-version` in `web/index.html` erhöhen, `python3 make_page.py` ausführen, `app/` pushen.
Schrift: Barlow (SIL Open Font License, siehe `assets/fonts/LICENSE.txt`).

## Nährwertdaten

Max Rubner-Institut (2025): Bundeslebensmittelschlüssel (BLS), Version 4.0 – Deutsche Nährstoffdatenbank. Karlsruhe.
DOI 10.25826/Data20251217-134202-0, https://www.blsdb.de, Lizenz [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/).
`data/bls.txt` ist ein Auszug mit Änderungen (beschrieben in `tools/make_bls.py`) und wird nicht vom Max Rubner-Institut veröffentlicht.

## Fremdbestandteile der Android-App

ZXing core 3.4.1 (Apache License 2.0, https://github.com/zxing/zxing) für die Strichcode-Erkennung.
Produktdaten: Open Food Facts (ODbL), abgefragt zur Laufzeit.

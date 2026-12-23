# Winterweg

Ziele-App für gesunde Gewohnheiten. `web/index.html` ist die Quelle der Seite, `app/` die ausgelieferte Fassung.
Die Android-App lädt beim Öffnen `app/version.json` und bei höherer Version `app/index.html`.

Neue Version: `ww-version` in `web/index.html` erhöhen, `python3 make_page.py` ausführen, `app/` pushen.
Schrift: Barlow (SIL Open Font License, siehe `assets/fonts/LICENSE.txt`).

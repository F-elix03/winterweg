package de.felix.winterweg;

import android.app.Activity;
import android.os.Bundle;
import android.widget.ScrollView;
import android.widget.TextView;

/** Erklärt in den Health-Connect-Einstellungen, wofür die Daten gelesen werden. */
public class PrivacyActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        TextView t = new TextView(this);
        int p = (int) (24 * getResources().getDisplayMetrics().density);
        t.setPadding(p, p * 2, p, p);
        t.setTextSize(18);
        t.setText("Winterweg liest Schritte, Trainings und Schlaf der letzten 7 Tage, um deine Ziele automatisch abzuhaken.\n\n"
                + "Die Werte werden nur in der App auf deinem Handy gespeichert und nicht an einen Server von Winterweg gesendet. "
                + "Falls du die Android-Sicherung eingeschaltet hast, kann dein Stand darin enthalten sein.\n\n"
                + "Das Internet nutzt die App nur, um neue Versionen herunterzuladen und um gescannte Strichcode-Nummern bei Open Food Facts nachzuschlagen. Kamerabilder verlassen das Handy nicht.");
        ScrollView s = new ScrollView(this);
        s.addView(t);
        setContentView(s);
    }
}

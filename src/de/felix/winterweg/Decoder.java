package de.felix.winterweg;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.NotFoundException;
import com.google.zxing.ReaderException;
import com.google.zxing.Result;
import com.google.zxing.common.BitArray;
import com.google.zxing.oned.EAN13Reader;
import com.google.zxing.oned.EAN8Reader;
import com.google.zxing.oned.OneDReader;

/**
 * Liest EAN-13-, EAN-8- und UPC-A-Codes aus dem Helligkeitsbild der Kamera, waagerecht und senkrecht.
 * Statt einzelner Bildzeilen werden Mittelwerte mehrerer Zeilen mit einer örtlichen Schwelle gelesen,
 * das ist bei Rauschen und Schatten deutlich zuverlässiger. Die Prüfziffer kontrolliert ZXing.
 */
final class Decoder {
    private static final int[] BAND = {8, 3};
    private final OneDReader e13 = new EAN13Reader(), e8 = new EAN8Reader();
    private static final int UP = 3;
    private float[] line = new float[0], min = new float[0], max = new float[0];

    String read(byte[] y, int w, int h) {
        for (int n : BAND) {
            String s = scan(y, w, h, w, 1, n);          // Striche senkrecht im Kamerabild
            if (s == null) s = scan(y, h, w, 1, w, n);  // Striche waagerecht (Handy hochkant)
            if (s != null) return s;
        }
        return null;
    }

    /** len = Länge einer Zeile, rows = Anzahl Zeilen, dr/dc = Schritt zur nächsten Zeile/Spalte im Puffer. */
    private String scan(byte[] y, int len, int rows, int dr, int dc, int n) {
        if (line.length < len) { line = new float[len]; min = new float[len]; max = new float[len]; }
        int mid = rows / 2;
        for (int i = 0; i < 28; i++) { // von der Mitte nach außen über die mittleren rund 60 %
            int r = mid + ((i & 1) == 0 ? 1 : -1) * ((i + 1) / 2) * rows / 46;
            if (r < 0 || r + n >= rows) continue;
            for (int c = 0; c < len; c++) {
                int v = 0;
                for (int k = 0; k < n; k++) v += y[(r + k) * dr + c * dc] & 255;
                line[c] = (float) v / n;
            }
            for (int size : new int[]{len / 40, len / 16}) {
                int blocks = (len + size - 1) / size;
                for (int k = 0; k < blocks; k++) {
                    float lo = 255, hi = 0;
                    for (int c = k * size; c < Math.min(len, (k + 1) * size); c++) { lo = Math.min(lo, line[c]); hi = Math.max(hi, line[c]); }
                    min[k] = lo;
                    max[k] = hi;
                }
                BitArray b = new BitArray(len * UP); // feiner abgetastet, damit schmale Striche genau vermessen werden
                for (int c = 0; c < len; c++) {
                    int k = c / size;
                    float lo = min[k], hi = max[k];
                    if (k > 0) { lo = Math.min(lo, min[k - 1]); hi = Math.max(hi, max[k - 1]); }
                    if (k < blocks - 1) { lo = Math.min(lo, min[k + 1]); hi = Math.max(hi, max[k + 1]); }
                    if (hi - lo < 36) continue; // einfarbige Fläche
                    float t = (lo + hi) / 2, next = c + 1 < len ? line[c + 1] : line[c];
                    for (int u = 0; u < UP; u++) if (line[c] + (next - line[c]) * u / UP < t) b.set(c * UP + u);
                }
                for (int turn = 0; turn < 2; turn++) {
                    if (turn == 1) b.reverse();
                    String s = one(e13, b);
                    if (s == null) s = one(e8, b);
                    if (s != null) return s;
                }
            }
        }
        return null;
    }

    private static String one(OneDReader r, BitArray b) {
        try {
            Result x = r.decodeRow(0, b, null);
            String t = x.getText();
            return x.getBarcodeFormat() == BarcodeFormat.EAN_8 ? (t.length() == 8 ? t : null) : t.length() == 13 ? t : null;
        } catch (NotFoundException e) { return null; } catch (ReaderException e) { return null; }
    }
}

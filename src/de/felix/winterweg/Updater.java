package de.felix.winterweg;

import android.content.Context;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import org.json.JSONObject;

/** Holt neue Seiteninhalte aus dem Repository. Die mitgelieferte Seite bleibt immer als Rückfall erhalten. */
final class Updater {
    static final String BASE = "https://raw.githubusercontent.com/F-elix03/winterweg/main/app/";
    static final int NATIVE = 3; // Stand der Handyfunktionen, die eine Seite voraussetzen darf
    private static final int MAX = 5_000_000;

    static File dir(Context c) { return new File(c.getFilesDir(), "www"); }

    private static int bundled(Context c) {
        try (InputStream in = c.getAssets().open("version.json")) { return new JSONObject(new String(all(in), "UTF-8")).getInt("version"); }
        catch (Exception e) { return 0; }
    }

    /** Adresse der neuesten funktionierenden Seite. */
    static String page(Context c) {
        android.content.SharedPreferences p = Alarms.prefs(c);
        int v = p.getInt("page", 0), tries = p.getInt("tries", 0);
        File f = new File(dir(c), v + ".html");
        if (v > bundled(c) && f.exists()) {
            if (tries < 3) {
                p.edit().putInt("tries", tries + 1).commit(); // ready() setzt den Zähler zurück
                return "file://" + f.getAbsolutePath();
            }
            p.edit().putInt("bad", v).putInt("page", 0).putInt("tries", 0).commit();
        }
        return "file:///android_asset/index.html";
    }

    /** @return 1 = neue Seite geladen, 2 = neue APK nötig, 0 = nichts Neues */
    static int check(Context c) throws Exception {
        android.content.SharedPreferences p = Alarms.prefs(c);
        JSONObject j = new JSONObject(new String(get("version.json"), "UTF-8"));
        int v = j.getInt("version");
        if (v <= Math.max(bundled(c), p.getInt("page", 0)) || v == p.getInt("bad", 0)) return 0;
        if (j.getInt("native") > NATIVE) return 2;
        byte[] html = get("index.html");
        StringBuilder h = new StringBuilder();
        for (byte b : MessageDigest.getInstance("SHA-256").digest(html)) h.append(String.format("%02x", b));
        if (!h.toString().equals(j.getString("sha256"))) return 0; // Server liefert noch die alte Datei
        File fonts = new File(dir(c), "fonts");
        fonts.mkdirs();
        for (String n : c.getAssets().list("fonts")) try (InputStream in = c.getAssets().open("fonts/" + n)) { write(new File(fonts, n), all(in)); }
        int old = p.getInt("page", 0);
        write(new File(dir(c), v + ".html"), html);
        p.edit().putInt("page", v).putInt("tries", 0).commit();
        if (old != v) new File(dir(c), old + ".html").delete();
        return 1;
    }

    private static byte[] get(String name) throws IOException {
        HttpURLConnection h = (HttpURLConnection) new URL(BASE + name).openConnection();
        h.setConnectTimeout(8000);
        h.setReadTimeout(15000);
        h.setUseCaches(false);
        try {
            if (h.getResponseCode() != 200) throw new IOException("HTTP " + h.getResponseCode());
            return all(h.getInputStream());
        } finally { h.disconnect(); }
    }

    private static byte[] all(InputStream in) throws IOException {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        byte[] b = new byte[16384];
        for (int n; (n = in.read(b)) > 0; ) { o.write(b, 0, n); if (o.size() > MAX) throw new IOException("zu groß"); }
        return o.toByteArray();
    }

    private static void write(File f, byte[] b) throws IOException {
        File t = new File(f.getPath() + ".tmp");
        try (FileOutputStream o = new FileOutputStream(t)) { o.write(b); }
        if (!t.renameTo(f)) throw new IOException("Speichern fehlgeschlagen");
    }
}

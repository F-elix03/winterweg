package de.felix.winterweg;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import org.json.JSONObject;

/** Zeigt die Seite an und stellt ihr die Handyfunktionen bereit. Die Seite selbst hat keinen Netzzugriff. */
public class MainActivity extends Activity {
    private static final String NOTIFY = "android.permission.POST_NOTIFICATIONS";
    private WebView web;
    private boolean dark, loaded, pending;
    private long checked;
    private String scanned;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        dark = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        android.content.SharedPreferences pr = Alarms.prefs(this);
        int bg = Color.parseColor(pr.getString(dark ? "botD" : "botL", dark ? "#0f1f24" : "#ffffff"));
        getWindow().setStatusBarColor(Color.parseColor(pr.getString(dark ? "topD" : "topL", dark ? "#17414a" : "#ffc2a6")));
        getWindow().setNavigationBarColor(bg);
        // 0x10 = SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR (ab API 26)
        getWindow().getDecorView().setSystemUiVisibility(dark ? 0 : View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | 0x10);
        web = new WebView(this);
        web.setBackgroundColor(bg);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true); // hier liegt der gespeicherte Stand
        s.setAllowFileAccess(true);
        s.setBlockNetworkLoads(true); // Gesundheitsdaten können die Seite nicht verlassen
        web.setWebViewClient(new WebViewClient() {
            @SuppressWarnings("deprecation")
            @Override public boolean shouldOverrideUrlLoading(WebView v, String url) { return true; } // kein Wegnavigieren
        });
        web.addJavascriptInterface(new Bridge(), "WinterwegApp");
        setContentView(web);
        load();
    }

    private void load() {
        pending = false;
        loaded = false;
        web.loadUrl(Updater.page(this) + (dark ? "#dark" : ""));
    }

    private void js(String code) { if (web != null) web.evaluateJavascript(code, null); }

    @Override protected void onResume() {
        super.onResume();
        web.onResume();
        if (pending) load();
        else if (loaded) { health(false); deliver(); }
        update();
    }

    private void update() {
        long now = System.currentTimeMillis();
        if (now - checked < 60000) return;
        checked = now;
        new Thread(new Runnable() { @Override public void run() {
            int r;
            try { r = Updater.check(getApplicationContext()); } catch (Exception offline) { return; }
            final int res = r;
            if (res != 0) runOnUiThread(new Runnable() { @Override public void run() {
                if (res == 1) { pending = true; if (loaded) js("window.wwUpdate&&wwUpdate()"); }
                else if (loaded) js("window.wwNative&&wwNative()");
            } });
        } }).start();
    }

    private void health(boolean ask) {
        try {
            if (Build.VERSION.SDK_INT < 34) { send(new JSONObject().put("state", "none")); return; }
            String[] p = {Health.STEPS, Health.EXERCISE, Health.SLEEP};
            boolean all = true;
            for (String x : p) all &= Health.has(this, x);
            if (ask && !all) { requestPermissions(p, 1); return; }
            new Health(this, new Health.Done() { @Override public void done(JSONObject o) { send(o); } }).read();
        } catch (Throwable t) {
            try { send(new JSONObject().put("state", "error").put("msg", t.toString())); } catch (Exception ignored) { }
        }
    }

    private void send(JSONObject o) { js("window.wwHealth&&wwHealth(" + o + ")"); }

    /** Übergibt den gescannten Code, sobald die Seite bereit ist. */
    private void deliver() {
        if (scanned == null || !loaded) return;
        js("window.wwScan&&wwScan('" + scanned + "')");
        scanned = null;
    }

    private void scan() {
        if (checkSelfPermission("android.permission.CAMERA") != PackageManager.PERMISSION_GRANTED) requestPermissions(new String[]{"android.permission.CAMERA"}, 3);
        else startActivityForResult(new Intent(this, ScanActivity.class), 4);
    }

    @Override protected void onActivityResult(int code, int res, Intent d) {
        String c = code == 4 && res == RESULT_OK && d != null ? d.getStringExtra("code") : null;
        if (c != null && c.matches("\\d{8,14}")) scanned = c;
    }

    private void askNotify() {
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(NOTIFY) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{NOTIFY}, 2);
    }

    @Override public void onRequestPermissionsResult(int code, String[] p, int[] r) {
        if (code == 1) health(false);
        if (code == 3) {
            if (r.length > 0 && r[0] == PackageManager.PERMISSION_GRANTED) scan();
            else js("window.wwNoCam&&wwNoCam()");
        }
    }

    @Override protected void onPause() { web.onPause(); super.onPause(); }
    @Override protected void onDestroy() { WebView w = web; web = null; w.destroy(); super.onDestroy(); }

    /** Wird von der Seite aus aufgerufen. */
    private final class Bridge {
        private void ui(Runnable r) { runOnUiThread(r); }

        @JavascriptInterface public String appVersion() { return "3.1"; }

        /** Farben von Status- und Navigationsleiste, passend zur gewählten Farbe der Seite. */
        @JavascriptInterface public void setBars(final String top, final String bottom) {
            if (!top.matches("#[0-9a-f]{6}") || !bottom.matches("#[0-9a-f]{6}")) return;
            ui(new Runnable() { @Override public void run() {
                getWindow().setStatusBarColor(Color.parseColor(top));
                getWindow().setNavigationBarColor(Color.parseColor(bottom));
                if (web != null) web.setBackgroundColor(Color.parseColor(bottom));
                Alarms.prefs(MainActivity.this).edit().putString(dark ? "topD" : "topL", top).putString(dark ? "botD" : "botL", bottom).apply();
            } });
        }

        @JavascriptInterface public void ready() { ui(new Runnable() { @Override public void run() {
            loaded = true;
            Alarms.prefs(MainActivity.this).edit().putInt("tries", 0).apply();
            health(false);
            deliver();
            if (pending) js("wwUpdate()");
        } }); }

        @JavascriptInterface public void applyUpdate() { ui(new Runnable() { @Override public void run() { if (pending) load(); } }); }

        @JavascriptInterface public void connectHealth() { ui(new Runnable() { @Override public void run() { health(true); } }); }

        @JavascriptInterface public void scan() { ui(new Runnable() { @Override public void run() { MainActivity.this.scan(); } }); }

        @JavascriptInterface public void lookup(final String code) {
            if (code == null || !code.matches("\\d{8,14}")) return;
            new Thread(new Runnable() { @Override public void run() {
                final JSONObject o = Products.get(code);
                ui(new Runnable() { @Override public void run() { js("window.wwProduct&&wwProduct(" + o + ")"); } });
            } }).start();
        }

        @JavascriptInterface public void openHealthSettings() { ui(new Runnable() { @Override public void run() {
            try {
                startActivity(new Intent("android.health.connect.action.MANAGE_HEALTH_PERMISSIONS").putExtra("android.intent.extra.PACKAGE_NAME", getPackageName()));
            } catch (Exception e) {
                startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName())));
            }
        } }); }

        @JavascriptInterface public void setReminder(final String hhmm) { ui(new Runnable() { @Override public void run() {
            Alarms.setReminder(MainActivity.this, hhmm);
            if (!hhmm.isEmpty()) askNotify();
        } }); }

        @JavascriptInterface public void setTimer(final String end) { ui(new Runnable() { @Override public void run() {
            long t = 0;
            try { t = Long.parseLong(end); } catch (NumberFormatException ignored) { }
            Alarms.setTimer(MainActivity.this, t);
            if (t > 0) askNotify();
        } }); }
    }
}

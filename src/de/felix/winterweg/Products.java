package de.felix.winterweg;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import org.json.JSONObject;

/** Fragt ein Produkt bei Open Food Facts ab. Übertragen wird nur die Strichcode-Nummer. */
final class Products {
    static JSONObject get(String code) {
        JSONObject o = new JSONObject();
        try {
            o.put("code", code);
            HttpURLConnection h = (HttpURLConnection) new URL("https://world.openfoodfacts.org/api/v2/product/" + code
                    + ".json?fields=product_name,product_name_de,brands,nutriments,serving_quantity,product_quantity").openConnection();
            h.setRequestProperty("User-Agent", "Winterweg/3.0 (Android; https://github.com/F-elix03/winterweg)");
            h.setConnectTimeout(8000);
            h.setReadTimeout(12000);
            try {
                int s = h.getResponseCode();
                if (s == 404) return o.put("state", "missing");
                if (s != 200) return o.put("state", "error");
                ByteArrayOutputStream b = new ByteArrayOutputStream();
                InputStream in = h.getInputStream();
                byte[] a = new byte[8192];
                for (int n; (n = in.read(a)) > 0; ) { b.write(a, 0, n); if (b.size() > 500000) return o.put("state", "error"); }
                JSONObject j = new JSONObject(b.toString("UTF-8")), p = j.optJSONObject("product");
                return p == null || j.optInt("status", 1) == 0 ? o.put("state", "missing") : o.put("state", "ok").put("p", p);
            } finally { h.disconnect(); }
        } catch (Exception e) {
            try { return o.put("state", "offline"); } catch (Exception x) { return o; }
        }
    }
}

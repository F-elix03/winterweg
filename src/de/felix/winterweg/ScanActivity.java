package de.felix.winterweg;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.hardware.Camera;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.List;

/** Kameraansicht für Strichcodes. Bilder werden nur im Speicher ausgewertet und nie abgelegt. */
@SuppressWarnings("deprecation")
public class ScanActivity extends Activity implements SurfaceHolder.Callback, Camera.PreviewCallback {
    private Camera cam;
    private SurfaceView view;
    private FrameLayout root;
    private TextView info;
    private HandlerThread thread;
    private Handler work;
    private final Decoder decoder = new Decoder();
    private int pw, ph;
    private String last;
    private boolean surface, resumed, done, light;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        float d = getResources().getDisplayMetrics().density;
        root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);
        view = new SurfaceView(this);
        root.addView(view, new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER));
        View frame = new View(this);
        GradientDrawable g = new GradientDrawable();
        g.setStroke((int) (3 * d), Color.parseColor("#5cc8d4"));
        g.setCornerRadius(14 * d);
        frame.setBackground(g);
        root.addView(frame, new FrameLayout.LayoutParams((int) (300 * d), (int) (170 * d), Gravity.CENTER));
        info = new TextView(this);
        info.setText("Halte den Strichcode in den Rahmen");
        info.setTextColor(Color.WHITE);
        info.setTextSize(18);
        info.setGravity(Gravity.CENTER);
        info.setBackgroundColor(0xB3143D46);
        info.setPadding((int) (16 * d), (int) (18 * d), (int) (16 * d), (int) (18 * d));
        root.addView(info, new FrameLayout.LayoutParams(-1, -2, Gravity.TOP));
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER);
        row.setPadding(0, 0, 0, (int) (28 * d));
        Button lamp = new Button(this), no = new Button(this);
        lamp.setText("Licht");
        no.setText("Abbrechen");
        row.addView(lamp);
        row.addView(no);
        root.addView(row, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
        setContentView(root);
        no.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { finish(); } });
        lamp.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { light(); } });
        view.getHolder().addCallback(this);
        root.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            @Override public void onLayoutChange(View v, int l, int t, int r, int bt, int a, int b2, int c, int e) {
                root.post(new Runnable() { @Override public void run() { fit(); } });
            }
        });
    }

    @Override protected void onResume() {
        super.onResume();
        resumed = true;
        thread = new HandlerThread("scan");
        thread.start();
        work = new Handler(thread.getLooper());
        if (surface) open();
    }

    @Override protected void onPause() {
        resumed = false;
        close();
        thread.quitSafely();
        super.onPause();
    }

    @Override public void surfaceCreated(SurfaceHolder h) { surface = true; if (resumed) open(); }
    @Override public void surfaceChanged(SurfaceHolder h, int f, int w, int hh) { }
    @Override public void surfaceDestroyed(SurfaceHolder h) { surface = false; close(); }

    private void open() {
        if (cam != null) return;
        try {
            Camera.CameraInfo ci = new Camera.CameraInfo();
            int id = 0;
            for (int i = 0; i < Camera.getNumberOfCameras(); i++) {
                Camera.getCameraInfo(i, ci);
                if (ci.facing == Camera.CameraInfo.CAMERA_FACING_BACK) { id = i; break; }
            }
            cam = Camera.open(id);
            Camera.Parameters p = cam.getParameters();
            Camera.Size best = null;
            for (Camera.Size s : p.getSupportedPreviewSizes())
                if (best == null || Math.abs(s.width * s.height - 1280 * 720) < Math.abs(best.width * best.height - 1280 * 720)) best = s;
            p.setPreviewSize(best.width, best.height);
            List<String> f = p.getSupportedFocusModes();
            if (f != null) for (String m : new String[]{Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE, Camera.Parameters.FOCUS_MODE_CONTINUOUS_VIDEO, Camera.Parameters.FOCUS_MODE_MACRO})
                if (f.contains(m)) { p.setFocusMode(m); break; }
            cam.setParameters(p);
            pw = best.width;
            ph = best.height;
            cam.setDisplayOrientation(ci.orientation % 360); // Ansicht ist fest hochkant, Rückkamera
            cam.setPreviewDisplay(view.getHolder());
            cam.startPreview();
            fit();
            cam.setOneShotPreviewCallback(this);
        } catch (Exception e) {
            close();
            info.setText("Die Kamera lässt sich nicht öffnen. Du kannst die Nummer unter dem Strichcode auch in die Suche tippen.");
        }
    }

    private void close() {
        if (cam == null) return;
        cam.setOneShotPreviewCallback(null);
        try { cam.stopPreview(); } catch (RuntimeException ignored) { }
        cam.release();
        cam = null;
        light = false;
    }

    /** Füllt den Bildschirm ohne Verzerrung. */
    private void fit() {
        if (pw == 0 || root.getWidth() == 0) return;
        float k = Math.max((float) root.getWidth() / ph, (float) root.getHeight() / pw);
        int w = Math.round(ph * k), h = Math.round(pw * k);
        FrameLayout.LayoutParams l = (FrameLayout.LayoutParams) view.getLayoutParams();
        if (l.width != w || l.height != h) { l.width = w; l.height = h; view.setLayoutParams(l); }
    }

    private void light() {
        if (cam == null) return;
        try {
            Camera.Parameters p = cam.getParameters();
            p.setFlashMode(light ? Camera.Parameters.FLASH_MODE_OFF : Camera.Parameters.FLASH_MODE_TORCH);
            cam.setParameters(p);
            light = !light;
        } catch (RuntimeException ignored) { }
    }

    @Override public void onPreviewFrame(final byte[] data, final Camera c) {
        if (data == null || done) return;
        final int w = pw, h = ph;
        work.post(new Runnable() { @Override public void run() {
            final String s = decoder.read(data, w, h);
            runOnUiThread(new Runnable() { @Override public void run() { result(s); } });
        } });
    }

    private void result(String s) {
        if (done || cam == null) return;
        if (s != null && s.equals(last)) { // zweimal gleich gelesen, dann ist der Code sicher
            done = true;
            root.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            setResult(RESULT_OK, new Intent().putExtra("code", s));
            finish();
            return;
        }
        if (s != null) last = s;
        cam.setOneShotPreviewCallback(this);
    }
}

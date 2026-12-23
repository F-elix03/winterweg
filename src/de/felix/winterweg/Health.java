package de.felix.winterweg;

import android.app.Activity;
import android.content.pm.PackageManager;
import android.health.connect.AggregateRecordsRequest;
import android.health.connect.AggregateRecordsResponse;
import android.health.connect.HealthConnectException;
import android.health.connect.HealthConnectManager;
import android.health.connect.ReadRecordsRequestUsingFilters;
import android.health.connect.ReadRecordsResponse;
import android.health.connect.TimeInstantRangeFilter;
import android.health.connect.datatypes.ExerciseSessionRecord;
import android.health.connect.datatypes.IntervalRecord;
import android.health.connect.datatypes.SleepSessionRecord;
import android.health.connect.datatypes.StepsRecord;
import android.os.OutcomeReceiver;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.Executor;
import org.json.JSONArray;
import org.json.JSONObject;

/** Liest die letzten 7 Tage aus Health Connect. Wird erst ab Android 14 geladen. */
final class Health {
    static final String STEPS = "android.permission.health.READ_STEPS",
            EXERCISE = "android.permission.health.READ_EXERCISE", SLEEP = "android.permission.health.READ_SLEEP";
    interface Done { void done(JSONObject o); }

    private final Activity act;
    private final HealthConnectManager hc;
    private final Executor exec;
    private final Done done;
    private final JSONObject days = new JSONObject();
    private final long[] start = new long[9]; // Tagesgrenzen, Index 7 = heute 24 Uhr
    private int open = 1;
    private String error;

    static boolean has(Activity a, String p) { return a.checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED; }

    Health(Activity a, Done d) {
        act = a;
        done = d;
        exec = new Executor() { @Override public void execute(Runnable r) { act.runOnUiThread(r); } };
        hc = (HealthConnectManager) a.getSystemService("healthconnect");
    }

    void read() throws Exception {
        JSONObject out = new JSONObject();
        if (hc == null) { done.done(out.put("state", "none")); return; }
        if (!has(act, STEPS) && !has(act, EXERCISE) && !has(act, SLEEP)) { done.done(out.put("state", "denied")); return; }
        Calendar c = Calendar.getInstance();
        c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0);
        c.add(Calendar.DATE, -6);
        for (int i = 0; i < 7; i++) {
            start[i] = c.getTimeInMillis();
            days.put(key(start[i]), new JSONObject());
            c.add(Calendar.DATE, 1);
        }
        start[7] = c.getTimeInMillis();
        if (has(act, STEPS)) for (int i = 0; i < 7; i++) steps(i);
        if (has(act, EXERCISE)) sessions(ExerciseSessionRecord.class, "walk", start[0]);
        if (has(act, SLEEP)) sessions(SleepSessionRecord.class, "sleep", start[0] - 86400000L);
        finish();
    }

    private static String key(long t) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(t);
        return String.format(Locale.ROOT, "%04d-%02d-%02d", c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DATE));
    }

    private static TimeInstantRangeFilter range(long a, long b) {
        return new TimeInstantRangeFilter.Builder().setStartTime(Instant.ofEpochMilli(a)).setEndTime(Instant.ofEpochMilli(b)).build();
    }

    private void steps(final int i) {
        long end = Math.min(start[i + 1], System.currentTimeMillis());
        if (end <= start[i]) return;
        open++;
        hc.aggregate(new AggregateRecordsRequest.Builder<Long>(range(start[i], end)).addAggregationType(StepsRecord.STEPS_COUNT_TOTAL).build(), exec,
                new OutcomeReceiver<AggregateRecordsResponse<Long>, HealthConnectException>() {
                    @Override public void onResult(AggregateRecordsResponse<Long> r) {
                        Long n = r.get(StepsRecord.STEPS_COUNT_TOTAL);
                        put(i, "steps", n == null ? 0 : n);
                        finish();
                    }
                    @Override public void onError(HealthConnectException e) { error = String.valueOf(e.getMessage()); finish(); }
                });
    }

    private <T extends IntervalRecord> void sessions(Class<T> type, final String name, long from) {
        open++;
        hc.readRecords(new ReadRecordsRequestUsingFilters.Builder<T>(type).setTimeRangeFilter(range(from, System.currentTimeMillis())).build(), exec,
                new OutcomeReceiver<ReadRecordsResponse<T>, HealthConnectException>() {
                    @Override public void onResult(ReadRecordsResponse<T> r) {
                        try { sum(r.getRecords(), name); } catch (Exception e) { error = e.toString(); }
                        finish();
                    }
                    @Override public void onError(HealthConnectException e) { error = String.valueOf(e.getMessage()); finish(); }
                });
    }

    /** Zählt überlappende Einträge mehrerer Apps nur einmal. Schlaf zählt zum Tag des Aufwachens. */
    private void sum(List<? extends IntervalRecord> all, String name) throws Exception {
        Set<Integer> walk = walkTypes();
        List<long[]> iv = new ArrayList<>();
        for (IntervalRecord x : all) {
            if (x instanceof ExerciseSessionRecord && !walk.contains(((ExerciseSessionRecord) x).getExerciseType())) continue;
            iv.add(new long[]{x.getStartTime().toEpochMilli(), x.getEndTime().toEpochMilli()});
        }
        Collections.sort(iv, new Comparator<long[]>() { @Override public int compare(long[] a, long[] b) { return Long.compare(a[0], b[0]); } });
        long[] ms = new long[7];
        long till = 0;
        for (long[] v : iv) {
            long a = Math.max(v[0], till);
            if (v[1] <= a) continue;
            till = v[1];
            for (int i = 0; i < 7; i++) if (v[1] > start[i] && v[1] <= start[i + 1]) ms[i] += v[1] - a;
        }
        for (int i = 0; i < 7; i++) put(i, name, ms[i] / 60000);
    }

    private static Set<Integer> walkTypes() throws Exception {
        Set<Integer> s = new HashSet<>();
        Class<?> t = Class.forName("android.health.connect.datatypes.ExerciseSessionType");
        for (String n : new String[]{"WALKING", "RUNNING", "RUNNING_TREADMILL", "HIKING"}) {
            try { s.add(t.getField("EXERCISE_SESSION_TYPE_" + n).getInt(null)); } catch (NoSuchFieldException ignored) { }
        }
        return s;
    }

    private void put(int i, String n, long v) {
        try { days.getJSONObject(key(start[i])).put(n, v); } catch (Exception e) { error = e.toString(); }
    }

    private void finish() {
        if (--open > 0) return;
        try {
            JSONArray miss = new JSONArray();
            if (!has(act, STEPS)) miss.put("Schritte");
            if (!has(act, EXERCISE)) miss.put("Training");
            if (!has(act, SLEEP)) miss.put("Schlaf");
            JSONObject o = new JSONObject().put("days", days).put("missing", miss);
            done.done(error == null ? o.put("state", "ok") : o.put("state", "error").put("msg", error));
        } catch (Exception ignored) { }
    }
}

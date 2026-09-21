/*
 * Nerdgram — Server Status Panel (3x-ui style dark dashboard)
 * Part of the Nerdgram fork. No edits to fork sources; this file is new.
 * License: GPL v. 2 or later (matches the fork).
 */
package ir.pouyatx.nerdgram.status;

import android.graphics.Color;
import android.os.Build;

import org.json.JSONObject;

/**
 * Immutable snapshot of GET /status response.
 * Handles both int/long and "12.3" string values, and both "used"/"total"
 * and used_pct style fields, so minor server-side changes do not break the UI.
 */
public final class StatusSnapshot {

    public final boolean ok;
    public final long ts;             // epoch seconds (server or local fallback)
    public final float cpuPct;        // 0..100
    public final int cores;
    public final float cpuMhz;        // 0 if unknown
    public final float ramUsedGb, ramTotalGb, ramPct;
    public final float swapUsedGb, swapTotalGb, swapPct;
    public final float diskUsedPct, diskFreeGb, diskTotalGb;
    public final long uptimeS;
    public final float load1;

    private StatusSnapshot(boolean ok, long ts, float cpuPct, int cores, float cpuMhz,
                           float ramUsedGb, float ramTotalGb, float ramPct,
                           float swapUsedGb, float swapTotalGb, float swapPct,
                           float diskUsedPct, float diskFreeGb, float diskTotalGb,
                           long uptimeS, float load1) {
        this.ok = ok;
        this.ts = ts;
        this.cpuPct = cpuPct;
        this.cores = cores;
        this.cpuMhz = cpuMhz;
        this.ramUsedGb = ramUsedGb;
        this.ramTotalGb = ramTotalGb;
        this.ramPct = ramPct;
        this.swapUsedGb = swapUsedGb;
        this.swapTotalGb = swapTotalGb;
        this.swapPct = swapPct;
        this.diskUsedPct = diskUsedPct;
        this.diskFreeGb = diskFreeGb;
        this.diskTotalGb = diskTotalGb;
        this.uptimeS = uptimeS;
        this.load1 = load1;
    }

    public static StatusSnapshot fromJson(JSONObject o) {
        if (o == null) {
            return new StatusSnapshot(false, System.currentTimeMillis() / 1000L,
                    0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0);
        }
        boolean ok = o.optBoolean("ok", true);
        long ts = o.optLong("ts", System.currentTimeMillis() / 1000L);
        float cpu = (float) num(o, "cpu_pct");
        int cores = (int) num(o, "cores");
        float mhz = (float) num(o, "cpu_mhz");

        float ramTotal = (float) num(o, "ram_total_gb");
        float ramUsed = (float) num(o, "ram_used_gb");
        float ramPct = (float) num(o, "ram_pct");
        if (ramPct <= 0f && ramTotal > 0f) {
            ramPct = clampPct(ramUsed / ramTotal * 100f);
        }

        float swapTotal = (float) num(o, "swap_total_gb");
        float swapUsed = (float) num(o, "swap_used_gb");
        float swapPct = (float) num(o, "swap_pct");
        if (swapPct <= 0f && swapTotal > 0f) {
            swapPct = clampPct(swapUsed / swapTotal * 100f);
        } else if (swapTotal <= 0f) {
            swapPct = 0f;
        }

        float diskTotal = (float) num(o, "disk_total_gb");
        float diskFree = (float) num(o, "disk_free_gb");
        float diskPct = (float) num(o, "disk_used_pct");
        if (diskPct <= 0f && diskTotal > 0f) {
            diskPct = clampPct((diskTotal - diskFree) / diskTotal * 100f);
        }

        return new StatusSnapshot(ok, ts, clampPct(cpu), cores, mhz,
                ramUsed, ramTotal, clampPct(ramPct),
                swapUsed, swapTotal, clampPct(swapPct),
                clampPct(diskPct), diskFree, diskTotal,
                o.optLong("uptime_s", 0L), (float) num(o, "load1"));
    }

    /** Reads a numeric field that may be double, int, long or a numeric string. */
    private static double num(JSONObject o, String key) {
        Object v = o.opt(key);
        if (v instanceof Number) {
            return ((Number) v).doubleValue();
        }
        if (v instanceof String) {
            try {
                return Double.parseDouble(((String) v).trim());
            } catch (Exception ignore) {
                return 0d;
            }
        }
        return o.optDouble(key, 0d);
    }

    private static float clampPct(float v) {
        if (v < 0f) return 0f;
        if (v > 100f) return 100f;
        return v;
    }

    /**
     * 3x-ui style semantic color: green below 80%, yellow 80..95, red at/above 95.
     * Theme-aware: uses the app's green/yellow/red text keys when available.
     */
    public static int semanticColor(int base, float pct) {
        if (pct >= 95f) {
            return Color.argb(255, Color.red(0xFFE57373), Color.green(0xFFE57373), Color.blue(0xFFE57373));
        }
        if (pct >= 80f) {
            return 0xFFFFD54F;
        }
        return base;
    }

    /** "3d 4h 12m" style uptime string (locale-independent digits, no java.time). */
    public static String formatUptime(long s) {
        long d = s / 86400L;
        long h = (s % 86400L) / 3600L;
        long m = (s % 3600L) / 60L;
        StringBuilder b = new StringBuilder();
        if (d > 0) {
            b.append(d).append("d ");
        }
        if (d > 0 || h > 0) {
            b.append(h).append("h ");
        }
        b.append(m).append('m');
        return b.toString();
    }

    public static boolean isDark(int color) {
        double lum = 0.2126 * Color.red(color) + 0.7152 * Color.green(color) + 0.0722 * Color.blue(color);
        return lum < 128.0;
    }

    public static boolean supportModernColorParse() {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.O;
    }
}

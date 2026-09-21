package ir.pouyatx.nerdgram.status;

import android.content.Context;
import android.content.SharedPreferences;

public final class StatusStorage {
    private static final String PREF_NAME = "nerdgram_status_prefs";
    private static final String KEY_URL = "status_url";
    private static final String KEY_TOKEN = "status_token";

    public static void save(Context context, String url, String token) {
        if (context == null) return;
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        prefs.edit().putString(KEY_URL, url).putString(KEY_TOKEN, token).apply();
    }

    public static String getUrl(Context context) {
        if (context == null) return "http://147.45.78.96:8088";
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).getString(KEY_URL, "http://147.45.78.96:8088");
    }

    public static String getToken(Context context) {
        if (context == null) return "";
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).getString(KEY_TOKEN, "");
    }

    public static boolean hasCredentials(Context context) {
        if (context == null) return false;
        String token = getToken(context);
        return token != null && !token.trim().isEmpty();
    }
}

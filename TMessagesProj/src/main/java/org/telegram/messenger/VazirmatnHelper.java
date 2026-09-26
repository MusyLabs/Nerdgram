package org.telegram.messenger;

import android.graphics.Typeface;
import android.os.Build;

import java.util.Hashtable;

/**
 * Loads and caches the Vazirmatn font from app assets (exactly once per
 * process, statically).
 *
 * <p>While {@code NekoConfig.vazirmatnFont} is enabled, all UI text requested
 * through {@link AndroidUtilities#getTypeface(String)} is rendered with
 * Vazirmatn: bold/medium asset variants map to Vazirmatn-Bold, everything
 * else maps to Vazirmatn-Regular. Every method is null-safe and returns
 * {@code null} on any loading failure so the caller can fall back to the
 * default typeface instead of crashing.
 *
 * <p>Expected asset layout (binaries added to the commit separately):
 * <ul>
 *     <li>{@code TMessagesProj/src/main/assets/fonts/vazirmatn/Vazirmatn-Regular.ttf}</li>
 *     <li>{@code TMessagesProj/src/main/assets/fonts/vazirmatn/Vazirmatn-Bold.ttf}</li>
 * </ul>
 */
public class VazirmatnHelper {

    public static final String PATH_REGULAR = "fonts/vazirmatn/Vazirmatn-Regular.ttf";
    public static final String PATH_BOLD = "fonts/vazirmatn/Vazirmatn-Bold.ttf";

    private static final Hashtable<String, Typeface> cache = new Hashtable<>();

    private VazirmatnHelper() {
    }

    /**
     * Returns the Vazirmatn typeface matching the requested asset path, or
     * {@code null} when the font cannot be used for that request (monospace
     * has no Vazirmatn variant, or the asset failed to load) so the caller
     * falls back to previous behavior.
     */
    public static Typeface getTypeface(String requestedAssetPath) {
        if (requestedAssetPath == null) {
            return null;
        }
        String lower = requestedAssetPath.toLowerCase();
        // No monospace variant of Vazirmatn: keep the default monospace behavior.
        if (lower.contains("mono")) {
            return null;
        }
        boolean bold = lower.contains("medium") || lower.contains("bold");
        return load(bold ? PATH_BOLD : PATH_REGULAR);
    }

    /**
     * Returns the cached Vazirmatn-Regular typeface, or {@code null} if the
     * asset failed to load so the caller keeps the default typeface.
     */
    public static Typeface getRegularTypeface() {
        return load(PATH_REGULAR);
    }

    private static Typeface load(String assetPath) {
        synchronized (cache) {
            if (!cache.containsKey(assetPath)) {
                try {
                    Typeface t;
                    if (Build.VERSION.SDK_INT >= 26) {
                        t = new Typeface.Builder(ApplicationLoader.applicationContext.getAssets(), assetPath).build();
                    } else {
                        t = Typeface.createFromAsset(ApplicationLoader.applicationContext.getAssets(), assetPath);
                    }
                    cache.put(assetPath, t);
                } catch (Exception e) {
                    if (BuildVars.LOGS_ENABLED) {
                        FileLog.e("Could not get typeface '" + assetPath + "' because " + e.getMessage());
                    }
                    return null;
                }
            }
            return cache.get(assetPath);
        }
    }
}

/*
 * Nerdgram — in-app update checker.
 * Unlike Nagram's UpdateHelper (which reads update metadata from a public
 * Telegram channel we do not control), this helper fetches the metadata from
 * our own server: {status-base-url}/update  (serves /etc/nerdgram/update_meta.json).
 * The base URL is the one configured in Server Monitoring (StatusStorage), so
 * the update endpoint follows the server address instead of a hardcoded IP.
 * JSON shape (all fields optional except version_code/version/timestamp):
 *     {"ok":true,"version_code":1251,"version":"12.10.1",
 *      "timestamp":1790005200,"can_not_skip":false,
 *      "sticker":0,"message":0,
 *      "url":"http://147.45.78.96:8088/apk"}
 * The APK itself is always downloaded from the plain url (never posted to a
 * Telegram channel), so in the common case this produces a url-only
 * TL_help_appUpdate (flag 4) — BlockingUpdateView and UpdateAppAlertDialog
 * are the UI consumers; url-only updates render as a download button that
 * opens the url in the browser.
 */
package tw.nekomimi.nekogram.helpers.remote;

import org.json.JSONObject;
import org.telegram.messenger.BuildConfig;
import org.telegram.messenger.FileLog;
import org.telegram.tgnet.TLRPC;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;

import tw.nekomimi.nekogram.NekoXConfig;

public class NerdgramUpdateHelper extends BaseRemoteHelper {
    private static final class InstanceHolder {
        private static final NerdgramUpdateHelper instance = new NerdgramUpdateHelper();
    }

    /**
     * Update metadata endpoint, derived from the server URL configured in
     * Server Monitoring. Falls back to the last-known server when unset.
     */
    public static String getMetadataUrl() {
        String base = ir.pouyatx.nerdgram.status.StatusStorage.getUrl(
                org.telegram.messenger.ApplicationLoader.applicationContext);
        if (base == null) {
            base = "";
        }
        base = base.trim();
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        if (base.isEmpty()) {
            base = "http://147.45.78.96:8088";
        }
        return base + "/update";
    }

    private static final int CONNECT_TIMEOUT_MS = 10_000;
    private static final int READ_TIMEOUT_MS = 10_000;

    public static NerdgramUpdateHelper getInstance() {
        return InstanceHolder.instance;
    }

    private boolean updateAlways = false;

    @Override
    protected void onError(String text, Delegate delegate) {
        delegate.onTLResponse(null, text);
    }

    @Override
    protected String getTag() {
        // unique shared-prefs cache key in BaseRemoteHelper.getJSON()/onLoadSuccess
        return "nerdgramupdate";
    }

    @Override
    public void load() {
        // BaseRemoteHelper.load() would fall into the TL channel search; keep
        // this class entirely off Nagram's channel and just refresh the cache.
        load((res, error) -> {

        });
    }

    @Override
    public void load(Delegate delegate) {
        // HTTP must never run on the main thread (NetworkOnMainThreadException)
        new Thread(() -> {
            try {
                String body = httpGet(getMetadataUrl());
                JSONObject json = new JSONObject(body);
                if (!json.optBoolean("ok", true)) {
                    // server flags the feed as down: report "no update"
                    delegate.onTLResponse(null, null);
                    return;
                }
                Update update = getShouldUpdateVersion(json);
                ArrayList<JSONObject> responses = new ArrayList<>();
                responses.add(json);
                onLoadSuccess(responses, delegate);
                if (update == null) {
                    delegate.onTLResponse(null, null);
                    return;
                }
                getNewVersionCallback(delegate, update);
            } catch (Exception e) {
                FileLog.e(e);
                delegate.onTLResponse(null, e.getMessage() == null ? "bad metadata" : e.getMessage());
            }
        }, "nerdgram-update-check").start();
    }

    /**
     * Minimal blocking HTTP GET; always called from a background thread.
     */
    private static String httpGet(String spec) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(spec).openConnection();
        try {
            connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
            connection.setReadTimeout(READ_TIMEOUT_MS);
            connection.setRequestMethod("GET");
            connection.setInstanceFollowRedirects(true);
            int code = connection.getResponseCode();
            if (code < 200 || code >= 300) {
                throw new IllegalStateException("HTTP " + code);
            }
            InputStream inputStream = connection.getInputStream();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int read;
            while ((read = inputStream.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        } finally {
            connection.disconnect();
        }
    }

    private Update getShouldUpdateVersion(JSONObject string) {
        long currentVersion = BuildConfig.VERSION_CODE;
        long currentTimestamp = BuildConfig.BUILD_TIMESTAMP;
        try {
            int versionCode = string.getInt("version_code");
            long timestamp = string.getLong("timestamp");
            if (versionCode > currentVersion
                    || (versionCode == currentVersion && timestamp > currentTimestamp)
                    || updateAlways) {
                if (updateAlways) {
                    updateAlways = false;
                }
                return new Update(
                        string.optBoolean("can_not_skip", false),
                        string.getString("version"),
                        versionCode,
                        timestamp,
                        string.optInt("sticker", 0),
                        string.optInt("message", 0),
                        string.getString("url")
                );
            }
        } catch (Exception ignored) {

        }
        return null;
    }

    private void getNewVersionCallback(Delegate delegate, Update json) {
        var update = new TLRPC.TL_help_appUpdate();
        update.version = json.version;
        update.can_not_skip = json.canNotSkip;
        if (json.url != null) {
            update.url = json.url;
            update.flags |= 4;
        }
        // same auto-update gate as UpdateHelper: channel 0 (OFF) suppresses
        // skippable update popups; can_not_skip still gets through.
        if (NekoXConfig.autoUpdateReleaseChannel == 0 && !update.can_not_skip) {
            delegate.onTLResponse(null, null);
            return;
        }
        delegate.onTLResponse(update, null);
    }

    public void checkNewVersionAvailable(Delegate delegate) {
        checkNewVersionAvailable(delegate, false);
    }

    public void checkNewVersionAvailable(Delegate delegate, boolean updateAlways_) {
        updateAlways = updateAlways_;
        load(delegate);
    }

    public static class Update {
        public Boolean canNotSkip;
        public String version;
        public Integer versionCode;
        public Long timeStamp;
        public Integer sticker;
        public Integer message;
        public String url;

        public Update(Boolean canNotSkip, String version, int versionCode, long timeStamp, int sticker, int message, String url) {
            this.canNotSkip = canNotSkip;
            this.version = version;
            this.versionCode = versionCode;
            this.timeStamp = timeStamp;
            this.sticker = sticker;
            this.message = message;
            this.url = url;
        }
    }
}

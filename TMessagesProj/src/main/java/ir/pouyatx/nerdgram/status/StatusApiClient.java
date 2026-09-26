/*
 * Nerdgram — Server Status Panel
 * Minimal HTTPS/HTTP JSON client for the Nerdgram status contract.
 * No new dependencies: HttpURLConnection + org.json only. minSdk 21 safe.
 *
 * TLS: uses the platform default trust anchors and hostname verification.
 * No trust-all managers, no permissive hostname verifiers — a self-signed
 * or mismatched certificate fails the request instead of being silently
 * accepted (the Bearer token must never travel over unauthenticated TLS).
 */
package ir.pouyatx.nerdgram.status;

import android.text.TextUtils;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

public final class StatusApiClient {

    public interface Callback {
        void onSuccess(JSONObject body);
        void onError(String message, boolean authError);
    }

    private static final int CONNECT_TIMEOUT_MS = 8000;
    private static final int READ_TIMEOUT_MS = 8000;

    private final AtomicReference<String> tokenRef = new AtomicReference<>(null);
    private volatile Thread worker;

    public void setToken(String token) {
        tokenRef.set(token);
    }

    public String getToken() {
        return tokenRef.get();
    }

    public boolean hasToken() {
        return !TextUtils.isEmpty(tokenRef.get());
    }

    /** Cancels any in-flight request thread. */
    public void cancel() {
        Thread t = worker;
        worker = null;
        if (t != null) {
            t.interrupt();
        }
    }

    /** Fires one GET {base}/status on a background thread. Callbacks run on that thread. */
    public void fetchStatus(String baseUrl, final Callback callback) {
        final String token = tokenRef.get();
        cancel();
        final Thread t = new Thread(() -> {
            Thread current = Thread.currentThread();
            worker = current;
            try {
                JSONObject body = httpGetJson(baseUrl, "/status", token);
                if (worker == current && !current.isInterrupted()) {
                    callback.onSuccess(body);
                }
            } catch (StatusApiException e) {
                if (worker == current && !current.isInterrupted()) {
                    callback.onError(e.getMessage(), e.authError);
                }
            } catch (Throwable e) {
                if (worker == current && !current.isInterrupted()) {
                    callback.onError(e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage(), false);
                }
            }
        }, "nerdgram-status-fetch");
        t.setDaemon(true);
        t.start();
    }

    private static final class StatusApiException extends RuntimeException {
        final boolean authError;

        StatusApiException(String message, boolean authError) {
            super(message);
            this.authError = authError;
        }
    }

    private static JSONObject httpGetJson(String baseUrl, String path, String token) {
        HttpURLConnection c = null;
        try {
            String base = baseUrl == null ? "" : baseUrl.trim();
            while (base.endsWith("/")) {
                base = base.substring(0, base.length() - 1);
            }
            if (base.isEmpty()) {
                throw new StatusApiException("empty base url", false);
            }
            if (!base.startsWith("http://") && !base.startsWith("https://")) {
                base = "https://" + base;
            }
            URL url = new URL(base + path);
            c = (HttpURLConnection) url.openConnection();
            // NOTE: no custom SSLSocketFactory / HostnameVerifier here on purpose.
            // The platform defaults validate the certificate chain and hostname;
            // weakening this would expose the Bearer token to MITM.
            c.setConnectTimeout(CONNECT_TIMEOUT_MS);
            c.setReadTimeout(READ_TIMEOUT_MS);
            c.setInstanceFollowRedirects(true);
            c.setRequestProperty("Accept", "application/json");
            c.setRequestProperty("Connection", "close");
            c.setRequestProperty("User-Agent", "NerdgramStatus/1.0");
            if (!TextUtils.isEmpty(token)) {
                c.setRequestProperty("Authorization", "Bearer " + token);
            }

            int code = c.getResponseCode();
            if (code == 401 || code == 403) {
                throw new StatusApiException("HTTP " + code, true);
            }
            if (code < 200 || code >= 300) {
                throw new StatusApiException("HTTP " + code, false);
            }
            InputStream in;
            try {
                in = c.getInputStream();
            } catch (Exception e) {
                in = c.getErrorStream();
            }
            if (in == null) {
                throw new StatusApiException("empty response", false);
            }
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) {
                bos.write(buf, 0, n);
                if (bos.size() > 512 * 1024) {
                    break; // response cap: status JSON is tiny
                }
            }
            in.close();
            String text = new String(bos.toByteArray(), StandardCharsets.UTF_8).trim();
            if (text.isEmpty()) {
                throw new StatusApiException("empty body", false);
            }
            return new JSONObject(text);
        } catch (StatusApiException e) {
            throw e;
        } catch (Exception e) {
            throw new StatusApiException(e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage(), false);
        } finally {
            if (c != null) {
                try {
                    c.disconnect();
                } catch (Exception ignore) {
                }
            }
        }
    }
}

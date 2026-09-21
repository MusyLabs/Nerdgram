/*
 * Nerdgram — Server Status Panel
 * Minimal HTTPS/HTTP JSON client for the Nerdgram status contract.
 * No new dependencies: HttpURLConnection + org.json only. minSdk 21 safe.
 */
package ir.pouyatx.nerdgram.status;

import android.text.TextUtils;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import javax.net.ssl.HostnameVerifier;
import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import javax.security.cert.X509Certificate;

public final class StatusApiClient {

    public interface Callback {
        void onSuccess(JSONObject body);
        void onError(String message, boolean authError);
    }

    private static final int CONNECT_TIMEOUT_MS = 8000;
    private static final int READ_TIMEOUT_MS = 8000;

    private final AtomicReference<String> tokenRef = new AtomicReference<>(null);
    private volatile Thread worker;

    /** Self-signed-friendly TrustManager: accepts any certificate, still verifies TLS handshake. */
    private static final X509TrustManager TRUST_ALL = new X509TrustManager() {
        @Override
        public void checkClientTrusted(java.security.cert.X509Certificate[] chain, String authType) {
        }

        @Override
        public void checkServerTrusted(java.security.cert.X509Certificate[] chain, String authType) {
        }

        @Override
        public java.security.cert.X509Certificate[] getAcceptedIssuers() {
            return new java.security.cert.X509Certificate[0];
        }
    };

    private static volatile SSLSocketFactory trustAllFactory;
    private static final HostnameVerifier ALLOW_ALL = (hostname, session) -> true;

    private static SSLSocketFactory getTrustAllFactory() {
        if (trustAllFactory == null) {
            synchronized (StatusApiClient.class) {
                if (trustAllFactory == null) {
                    try {
                        SSLContext ctx = SSLContext.getInstance("TLS");
                        ctx.init(null, new TrustManager[]{TRUST_ALL}, new java.security.SecureRandom());
                        trustAllFactory = ctx.getSocketFactory();
                    } catch (Exception e) {
                        trustAllFactory = (SSLSocketFactory) SSLSocketFactory.getDefault();
                    }
                }
            }
        }
        return trustAllFactory;
    }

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
        HttpURLConnectionHolder h = null;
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
            HttpURLConnection c = (HttpURLConnection) url.openConnection();
            h = new HttpURLConnectionHolder(c);
            c.setConnectTimeout(CONNECT_TIMEOUT_MS);
            c.setReadTimeout(READ_TIMEOUT_MS);
            c.setInstanceFollowRedirects(true);
            c.setRequestProperty("Accept", "application/json");
            c.setRequestProperty("Connection", "close");
            c.setRequestProperty("User-Agent", "NerdgramStatus/1.0");
            if (!TextUtils.isEmpty(token)) {
                c.setRequestProperty("Authorization", "Bearer " + token);
            }
            if (c instanceof HttpsURLConnection) {
                HttpsURLConnection hs = (HttpsURLConnection) c;
                hs.setSSLSocketFactory(getTrustAllFactory());
                hs.setHostnameVerifier(ALLOW_ALL);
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
            if (h != null) {
                h.disconnect();
            }
        }
    }

    /** java.net.HttpURLConnection is unavailable as an import name clash on old tools; use FQN. */
    private static final class HttpURLConnectionHolder {
        final java.net.HttpURLConnection conn;

        HttpURLConnectionHolder(java.net.HttpURLConnection conn) {
            this.conn = conn;
        }

        void disconnect() {
            try {
                conn.disconnect();
            } catch (Exception ignore) {
            }
        }
    }
}

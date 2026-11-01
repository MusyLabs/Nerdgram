package tw.nekomimi.nekogram.helpers;

public class AnalyticsHelper {
    public static void start(android.app.Application application) {
        // telemetry stripped for Nerdgram — no crash reporting, nothing leaves the device
    }

    public static void trackEvent(String event, java.util.HashMap<String, String> map) {
        // telemetry stripped for Nerdgram — no event leaves the device
    }

    public static void captureException(Throwable e) {
        // no-op: local log only
        android.util.Log.e("Nerdgram", "uncaught", e);
    }
}

package ir.pouyatx.nerdgram.status;

import android.content.Context;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONObject;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.ActionBarMenu;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;

public class StatusPanelFragment extends BaseFragment {

    private final Handler handler = new Handler(Looper.getMainLooper());
    private StatusApiClient client;
    private boolean isRunning = false;

    private StatusGaugeView cpuGauge;
    private StatusGaugeView ramGauge;
    private StatusGaugeView swapGauge;
    private StatusGaugeView diskGauge;
    private CpuSparklineView sparklineView;
    private TextView infoText;

    private final Runnable pollTask = new Runnable() {
        @Override
        public void run() {
            if (!isRunning) return;
            fetchData();
            handler.postDelayed(this, 3000);
        }
    };

    @Override
    public boolean onFragmentCreate() {
        client = new StatusApiClient();
        return super.onFragmentCreate();
    }

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setAllowOverlayTitle(true);
        actionBar.setTitle("وضعیت زنده سرور");
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                } else if (id == 1) {
                    fetchData();
                }
            }
        });

        ActionBarMenu menu = actionBar.createMenu();
        menu.addItem(1, R.drawable.ic_ab_other);

        FrameLayout fragmentView = new FrameLayout(context);
        fragmentView.setBackgroundColor(0xFF0F141C); // dark 3x-ui background

        ScrollView scrollView = new ScrollView(context);
        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(AndroidUtilities.dp(16), AndroidUtilities.dp(16), AndroidUtilities.dp(16), AndroidUtilities.dp(32));

        // Top gauges row 1: CPU & RAM
        LinearLayout row1 = new LinearLayout(context);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        cpuGauge = new StatusGaugeView(context);
        cpuGauge.setLabel("CPU", "بار پردازنده");
        ramGauge = new StatusGaugeView(context);
        ramGauge.setLabel("RAM", "حافظه رم");

        row1.addView(cpuGauge, new LinearLayout.LayoutParams(0, AndroidUtilities.dp(180), 1f));
        row1.addView(ramGauge, new LinearLayout.LayoutParams(0, AndroidUtilities.dp(180), 1f));
        content.addView(row1);

        // Gauges row 2: SWAP & Disk
        LinearLayout row2 = new LinearLayout(context);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        swapGauge = new StatusGaugeView(context);
        swapGauge.setLabel("SWAP", "فضای تعویض");
        diskGauge = new StatusGaugeView(context);
        diskGauge.setLabel("DISK", "دیسک سرور");

        row2.addView(swapGauge, new LinearLayout.LayoutParams(0, AndroidUtilities.dp(180), 1f));
        row2.addView(diskGauge, new LinearLayout.LayoutParams(0, AndroidUtilities.dp(180), 1f));
        content.addView(row2);

        // Sparkline section
        TextView sparklineTitle = new TextView(context);
        sparklineTitle.setText("تاریخچه فعالیت CPU (۶۰ ثانیه اخیر)");
        sparklineTitle.setTextColor(0xFF90A4AE);
        sparklineTitle.setTextSize(13);
        sparklineTitle.setPadding(AndroidUtilities.dp(4), AndroidUtilities.dp(16), 0, AndroidUtilities.dp(8));
        content.addView(sparklineTitle);

        sparklineView = new CpuSparklineView(context);
        content.addView(sparklineView, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, AndroidUtilities.dp(100)));

        // System details text
        infoText = new TextView(context);
        infoText.setTextColor(0xFFB0BEC5);
        infoText.setTextSize(13);
        infoText.setTypeface(Typeface.MONOSPACE);
        infoText.setPadding(AndroidUtilities.dp(4), AndroidUtilities.dp(16), 0, 0);
        infoText.setText("در حال دریافت اطلاعات از سرور…");
        content.addView(infoText);

        scrollView.addView(content);
        fragmentView.addView(scrollView);

        return fragmentView;
    }

    @Override
    public void onResume() {
        super.onResume();
        isRunning = true;
        handler.post(pollTask);
    }

    @Override
    public void onPause() {
        super.onPause();
        isRunning = false;
        handler.removeCallbacks(pollTask);
    }

    private void fetchData() {
        String url = StatusStorage.getUrl(getParentActivity());
        String token = StatusStorage.getToken(getParentActivity());
        if (client == null) client = new StatusApiClient();
        client.setToken(token);
        client.fetchStatus(url, new StatusApiClient.Callback() {
            @Override
            public void onSuccess(JSONObject body) {
                StatusSnapshot snap = StatusSnapshot.fromJson(body);
                AndroidUtilities.runOnUIThread(() -> updateUI(snap));
            }

            @Override
            public void onError(String message, boolean authError) {
                AndroidUtilities.runOnUIThread(() -> {
                    if (infoText != null) {
                        infoText.setText(authError ? "خطای احراز هویت: توکن نامعتبر است." : "خطا در اتصال: " + message);
                    }
                });
            }
        });
    }

    private void updateUI(StatusSnapshot s) {
        if (!s.ok) return;
        if (cpuGauge != null) {
            cpuGauge.setValue(s.cpuPct);
            cpuGauge.setSubLabel(s.cores + " Cores @ " + (int) s.cpuMhz + "MHz");
        }
        if (ramGauge != null) {
            ramGauge.setValue(s.ramPct);
            ramGauge.setSubLabel(String.format(java.util.Locale.US, "%.1f / %.1f GB", s.ramUsedGb, s.ramTotalGb));
        }
        if (swapGauge != null) {
            swapGauge.setValue(s.swapPct);
            swapGauge.setSubLabel(String.format(java.util.Locale.US, "%.1f / %.1f GB", s.swapUsedGb, s.swapTotalGb));
        }
        if (diskGauge != null) {
            diskGauge.setValue(s.diskUsedPct);
            diskGauge.setSubLabel(String.format(java.util.Locale.US, "Free: %.1f GB", s.diskFreeGb));
        }
        if (sparklineView != null) {
            sparklineView.addSample(s.cpuPct);
        }
        if (infoText != null) {
            long hours = s.uptimeS / 3600;
            long mins = (s.uptimeS % 3600) / 60;
            infoText.setText(String.format(java.util.Locale.US,
                    "Uptime: %dh %dm | Load: %.2f\nUpdated: %s",
                    hours, mins, s.load1,
                    new java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.US).format(new java.util.Date(s.ts * 1000L))
            ));
        }
    }
}

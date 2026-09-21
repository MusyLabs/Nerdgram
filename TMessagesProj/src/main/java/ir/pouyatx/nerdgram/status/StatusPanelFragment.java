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

import java.util.Locale;

public class StatusPanelFragment extends BaseFragment {

    private StatusGaugeView cpuGauge;
    private StatusGaugeView ramGauge;
    private StatusGaugeView swapGauge;
    private StatusGaugeView diskGauge;
    private CpuSparklineView sparklineView;
    private TextView infoText;

    private StatusApiClient client;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean isRunning = false;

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
        actionBar.setTitle("وضعیت سرور");
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                } else if (id == 1) {
                    fetchData();
                } else if (id == 2) {
                    StatusStorage.save(getParentActivity(), "", "");
                    presentFragment(new StatusTokenEntryFragment(), true);
                }
            }
        });

        ActionBarMenu menu = actionBar.createMenu();
        menu.addItem(1, R.drawable.ic_ab_other);
        menu.addItem(2, R.drawable.msg_settings);

        FrameLayout fragmentView = new FrameLayout(context);
        fragmentView.setBackgroundColor(0xFF0F1117);

        ScrollView scrollView = new ScrollView(context);
        scrollView.setFillViewport(true);

        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(AndroidUtilities.dp(16), AndroidUtilities.dp(16), AndroidUtilities.dp(16), AndroidUtilities.dp(24));

        LinearLayout row1 = new LinearLayout(context);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        cpuGauge = new StatusGaugeView(context);
        ramGauge = new StatusGaugeView(context);
        cpuGauge.setProgress(0f, "CPU", "در حال دریافت...");
        ramGauge.setProgress(0f, "RAM", "در حال دریافت...");
        LinearLayout.LayoutParams p1 = new LinearLayout.LayoutParams(0, AndroidUtilities.dp(160), 1f);
        p1.rightMargin = AndroidUtilities.dp(8);
        LinearLayout.LayoutParams p2 = new LinearLayout.LayoutParams(0, AndroidUtilities.dp(160), 1f);
        p2.leftMargin = AndroidUtilities.dp(8);
        row1.addView(cpuGauge, p1);
        row1.addView(ramGauge, p2);
        content.addView(row1);

        LinearLayout row2 = new LinearLayout(context);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        row2.setPadding(0, AndroidUtilities.dp(16), 0, 0);
        swapGauge = new StatusGaugeView(context);
        diskGauge = new StatusGaugeView(context);
        swapGauge.setProgress(0f, "SWAP", "در حال دریافت...");
        diskGauge.setProgress(0f, "DISK", "در حال دریافت...");
        row2.addView(swapGauge, p1);
        row2.addView(diskGauge, p2);
        content.addView(row2);

        TextView sparkTitle = new TextView(context);
        sparkTitle.setText("تاریخچه فعالیت پردازنده (CPU)");
        sparkTitle.setTextColor(0xFF8A93B2);
        sparkTitle.setTextSize(13);
        sparkTitle.setPadding(0, AndroidUtilities.dp(24), 0, AndroidUtilities.dp(8));
        content.addView(sparkTitle);

        sparklineView = new CpuSparklineView(context);
        LinearLayout.LayoutParams sparkParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, AndroidUtilities.dp(90)
        );
        content.addView(sparklineView, sparkParams);

        infoText = new TextView(context);
        infoText.setTextColor(0xFF8A93B2);
        infoText.setTextSize(12);
        infoText.setGravity(Gravity.CENTER_HORIZONTAL);
        infoText.setPadding(0, AndroidUtilities.dp(20), 0, 0);
        infoText.setText("در حال اتصال به سرور…");
        content.addView(infoText);

        scrollView.addView(content);
        fragmentView.addView(scrollView);
        this.fragmentView = fragmentView;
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
            cpuGauge.animateTo(s.cpuPct, "CPU", s.cores + " Cores @ " + (int) s.cpuMhz + "MHz");
        }
        if (ramGauge != null) {
            ramGauge.animateTo(s.ramPct, "RAM", String.format(Locale.US, "%.1f / %.1f GB", s.ramUsedGb, s.ramTotalGb));
        }
        if (swapGauge != null) {
            swapGauge.animateTo(s.swapPct, "SWAP", String.format(Locale.US, "%.1f / %.1f GB", s.swapUsedGb, s.swapTotalGb));
        }
        if (diskGauge != null) {
            diskGauge.animateTo(s.diskUsedPct, "DISK", String.format(Locale.US, "Free: %.1f GB", s.diskFreeGb));
        }
        if (sparklineView != null) {
            sparklineView.pushValue(s.cpuPct);
        }
        if (infoText != null) {
            long hours = s.uptimeS / 3600;
            long mins = (s.uptimeS % 3600) / 60;
            infoText.setText(String.format(Locale.US,
                    "Uptime: %dh %dm | Load: %.2f\nUpdated: %s",
                    hours, mins, s.load1,
                    new java.text.SimpleDateFormat("HH:mm:ss", Locale.US).format(new java.util.Date(s.ts * 1000L))
            ));
        }
    }
}

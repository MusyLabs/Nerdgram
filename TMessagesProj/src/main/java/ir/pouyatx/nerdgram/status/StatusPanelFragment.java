package ir.pouyatx.nerdgram.status;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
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

import java.util.Locale;

public class StatusPanelFragment extends BaseFragment {

    private static final int COLOR_CARD_BG = 0xFF1B2431;
    private static final int COLOR_CARD_BORDER = 0xFF2A3548;
    private static final int COLOR_SUBTEXT = 0xFF8A93B2;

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
        actionBar.setTitle("Server Monitoring");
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

        // Row 1: CPU + RAM cards
        LinearLayout row1 = new LinearLayout(context);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        cpuGauge = new StatusGaugeView(context);
        cpuGauge.setProgress(0f, "Loading…");
        ramGauge = new StatusGaugeView(context);
        ramGauge.setProgress(0f, "Loading…");
        row1.addView(buildGaugeCard(context, "CPU", cpuGauge), rowParams(true));
        row1.addView(buildGaugeCard(context, "RAM", ramGauge), rowParams(false));
        content.addView(row1);

        // Row 2: SWAP + DISK cards
        LinearLayout row2 = new LinearLayout(context);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        swapGauge = new StatusGaugeView(context);
        swapGauge.setProgress(0f, "Loading…");
        diskGauge = new StatusGaugeView(context);
        diskGauge.setProgress(0f, "Loading…");
        row2.addView(buildGaugeCard(context, "SWAP", swapGauge), rowParams(true));
        row2.addView(buildGaugeCard(context, "DISK", diskGauge), rowParams(false));
        LinearLayout.LayoutParams row2Params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        row2Params.topMargin = AndroidUtilities.dp(8);
        content.addView(row2, row2Params);

        // CPU history card (full width)
        FrameLayout sparkCard = createCard(context);
        LinearLayout sparkInner = cardInner(context, sparkCard, 10, 8);
        TextView sparkTitle = new TextView(context);
        sparkTitle.setText("CPU History");
        sparkTitle.setTextColor(COLOR_SUBTEXT);
        sparkTitle.setTextSize(13);
        sparkTitle.setTypeface(AndroidUtilities.getTypeface("fonts/rmedium.ttf"));
        sparkInner.addView(sparkTitle, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        sparklineView = new CpuSparklineView(context);
        LinearLayout.LayoutParams sparkParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, AndroidUtilities.dp(90));
        sparkParams.topMargin = AndroidUtilities.dp(8);
        sparkInner.addView(sparklineView, sparkParams);
        LinearLayout.LayoutParams sparkCardParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sparkCardParams.topMargin = AndroidUtilities.dp(8);
        content.addView(sparkCard, sparkCardParams);

        // Info card (full width)
        FrameLayout infoCard = createCard(context);
        LinearLayout infoInner = cardInner(context, infoCard, 10, 10);
        infoText = new TextView(context);
        infoText.setTextColor(COLOR_SUBTEXT);
        infoText.setTextSize(12);
        infoText.setGravity(Gravity.CENTER_HORIZONTAL);
        infoText.setText("Connecting to server…");
        infoInner.addView(infoText, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams infoCardParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        infoCardParams.topMargin = AndroidUtilities.dp(8);
        content.addView(infoCard, infoCardParams);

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
                        infoText.setText(authError ? "Auth error: invalid token" : "Connection error: " + message);
                    }
                });
            }
        });
    }

    private void updateUI(StatusSnapshot s) {
        if (!s.ok) return;
        if (cpuGauge != null) {
            String cpuSub = s.cores + "c @ " + (int) s.cpuMhz + "MHz";
            cpuGauge.animateTo(s.cpuPct, cpuSub);
        }
        if (ramGauge != null) {
            ramGauge.animateTo(s.ramPct, String.format(Locale.US, "%.1f / %.1f GB", s.ramUsedGb, s.ramTotalGb));
        }
        if (swapGauge != null) {
            swapGauge.animateTo(s.swapPct, String.format(Locale.US, "%.1f / %.1f GB", s.swapUsedGb, s.swapTotalGb));
        }
        if (diskGauge != null) {
            diskGauge.animateTo(s.diskUsedPct, String.format(Locale.US, "Free: %.1f GB", s.diskFreeGb));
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

    /** Rounded dark card, 3x-ui style. */
    private FrameLayout createCard(Context context) {
        FrameLayout card = new FrameLayout(context);
        GradientDrawable background = new GradientDrawable();
        background.setColor(COLOR_CARD_BG);
        background.setCornerRadius(AndroidUtilities.dp(12));
        background.setStroke(AndroidUtilities.dp(1), COLOR_CARD_BORDER);
        card.setBackgroundDrawable(background);
        return card;
    }

    private LinearLayout cardInner(Context context, FrameLayout card, int padTopDp, int padBottomDp) {
        LinearLayout inner = new LinearLayout(context);
        inner.setOrientation(LinearLayout.VERTICAL);
        inner.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(padTopDp), AndroidUtilities.dp(12), AndroidUtilities.dp(padBottomDp));
        card.addView(inner, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return inner;
    }

    private FrameLayout buildGaugeCard(Context context, String title, StatusGaugeView gauge) {
        FrameLayout card = createCard(context);
        LinearLayout inner = cardInner(context, card, 6, 6);
        TextView titleView = new TextView(context);
        titleView.setText(title);
        titleView.setTextColor(COLOR_SUBTEXT);
        titleView.setTextSize(12);
        titleView.setTypeface(AndroidUtilities.getTypeface("fonts/rmedium.ttf"));
        titleView.setGravity(Gravity.CENTER_HORIZONTAL);
        inner.addView(titleView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams gaugeParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, AndroidUtilities.dp(168));
        inner.addView(gauge, gaugeParams);
        return card;
    }

    private LinearLayout.LayoutParams rowParams(boolean first) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        if (first) {
            lp.rightMargin = AndroidUtilities.dp(4);
        } else {
            lp.leftMargin = AndroidUtilities.dp(4);
        }
        return lp;
    }
}

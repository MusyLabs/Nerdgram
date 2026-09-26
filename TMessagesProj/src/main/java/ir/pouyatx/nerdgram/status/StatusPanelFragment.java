/*
 * Nerdgram — Server Status Panel
 * Live server dashboard: hero status card with CPU ring, compact resource
 * rows (RAM / swap / disk) with per-metric sparklines, and a smooth CPU
 * history chart with rolling avg/max/min. Theme-aware (dark & light),
 * lifecycle-safe polling with stale detection and auth/error states.
 */
package ir.pouyatx.nerdgram.status;

import android.animation.ObjectAnimator;
import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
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

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class StatusPanelFragment extends BaseFragment {

    private static final long POLL_INTERVAL_MS = 3000L;
    private static final long STALE_AFTER_MS = 10000L;
    private static final int HISTORY_CAP = 64; // ~3.2 min at 3s polling

    private static final int ACCENT = 0xFF2DD4BF;
    private static final int COLOR_OK = 0xFF4CAF50;
    private static final int COLOR_WARN = 0xFFFFB300;
    private static final int COLOR_CRIT = 0xFFEF5350;

    // Hero
    private View statusDot;
    private TextView statusLabel;
    private TextView livePill;
    private ObjectAnimator livePulse;
    private StatusRingView cpuRing;
    private TextView loadValue;
    private TextView uptimeValue;
    private TextView updatedLine;

    // Resources
    private ResourceRowView ramRow;
    private ResourceRowView swapRow;
    private ResourceRowView diskRow;

    // History
    private MetricChartView cpuChart;
    private TextView statAvg;
    private TextView statMax;
    private TextView statMin;
    private TextView statCores;

    // State card (error / auth)
    private View stateCard;
    private TextView stateTitle;
    private TextView stateText;
    private TextView stateAction;
    private boolean stateIsAuth;

    private final HistoryBuffer cpuHist = new HistoryBuffer(HISTORY_CAP);
    private final HistoryBuffer ramHist = new HistoryBuffer(HISTORY_CAP);
    private final HistoryBuffer swapHist = new HistoryBuffer(HISTORY_CAP);
    private final HistoryBuffer diskHist = new HistoryBuffer(HISTORY_CAP);

    private StatusApiClient client;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean isRunning;
    private boolean inFlight;
    private long lastSuccessAt;
    private int lastCores;

    private final Runnable pollTask = new Runnable() {
        @Override
        public void run() {
            if (!isRunning) {
                return;
            }
            if (lastSuccessAt != 0 && SystemClock.elapsedRealtime() - lastSuccessAt > STALE_AFTER_MS) {
                showStale();
            }
            fetchData();
            handler.postDelayed(this, POLL_INTERVAL_MS);
        }
    };

    // ---------- theme ----------

    private int cBg() {
        return Theme.getColor(Theme.key_windowBackgroundGray);
    }

    private int cCard() {
        return Theme.getColor(Theme.key_windowBackgroundWhite);
    }

    private int cText() {
        return Theme.getColor(Theme.key_windowBackgroundWhiteBlackText);
    }

    private int cSub() {
        return Theme.getColor(Theme.key_windowBackgroundWhiteGrayText);
    }

    private int cBorder() {
        return Theme.getColor(Theme.key_divider);
    }

    // ---------- lifecycle ----------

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
        fragmentView.setBackgroundColor(cBg());

        ScrollView scrollView = new ScrollView(context);
        scrollView.setFillViewport(true);

        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        int pad = AndroidUtilities.dp(16);
        content.setPadding(pad, pad, pad, AndroidUtilities.dp(24));

        content.addView(buildHeroCard(context));
        content.addView(sectionLabel(context, "RESOURCES"), lpTop(16));
        content.addView(buildResourcesCard(context));
        content.addView(sectionLabel(context, "CPU HISTORY"), lpTop(16));
        content.addView(buildHistoryCard(context));

        stateCard = buildStateCard(context);
        stateCard.setVisibility(View.GONE);
        content.addView(stateCard, lpTop(12));

        scrollView.addView(content);
        fragmentView.addView(scrollView);
        this.fragmentView = fragmentView;

        setLoadingState();
        return fragmentView;
    }

    @Override
    public void onResume() {
        super.onResume();
        isRunning = true;
        startLivePulse();
        handler.post(pollTask);
    }

    @Override
    public void onPause() {
        super.onPause();
        isRunning = false;
        handler.removeCallbacks(pollTask);
        stopLivePulse();
        if (client != null) {
            client.cancel();
        }
        inFlight = false;
    }

    @Override
    public void onFragmentDestroy() {
        handler.removeCallbacks(pollTask);
        stopLivePulse();
        if (client != null) {
            client.cancel();
        }
        super.onFragmentDestroy();
    }

    // ---------- cards ----------

    private FrameLayout buildHeroCard(Context context) {
        FrameLayout card = card(context);
        LinearLayout inner = cardInner(context, card, 16, 14);

        // Status row: dot + label ............ LIVE pill
        LinearLayout top = new LinearLayout(context);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        statusDot = new View(context);
        statusDot.setBackgroundDrawable(dotDrawable(cSub()));
        top.addView(statusDot, new LinearLayout.LayoutParams(AndroidUtilities.dp(10), AndroidUtilities.dp(10)));

        statusLabel = new TextView(context);
        statusLabel.setTextSize(14f);
        statusLabel.setTypeface(AndroidUtilities.getTypeface("fonts/rmedium.ttf"));
        statusLabel.setTextColor(cText());
        statusLabel.setText("Connecting…");
        LinearLayout.LayoutParams labelLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        labelLp.leftMargin = AndroidUtilities.dp(8);
        top.addView(statusLabel, labelLp);

        livePill = new TextView(context);
        livePill.setTextSize(11f);
        livePill.setTypeface(AndroidUtilities.getTypeface("fonts/rmedium.ttf"));
        livePill.setGravity(Gravity.CENTER);
        livePill.setTextColor(0xFFFFFFFF);
        int pw = AndroidUtilities.dp(8);
        livePill.setPadding(pw, AndroidUtilities.dp(3), pw, AndroidUtilities.dp(3));
        livePill.setBackgroundDrawable(pillDrawable(COLOR_OK));
        livePill.setText("LIVE");
        livePill.setVisibility(View.INVISIBLE);
        top.addView(livePill);

        inner.addView(top, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // Middle: ring + load/uptime column
        LinearLayout mid = new LinearLayout(context);
        mid.setOrientation(LinearLayout.HORIZONTAL);
        mid.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams midLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        midLp.topMargin = AndroidUtilities.dp(12);

        cpuRing = new StatusRingView(context);
        cpuRing.setAccentColor(ACCENT);
        cpuRing.setTrackColor(trackColor());
        cpuRing.setTextColor(cText());
        cpuRing.setLabelColor(cSub());
        mid.addView(cpuRing, new LinearLayout.LayoutParams(AndroidUtilities.dp(148), AndroidUtilities.dp(148)));

        LinearLayout col = new LinearLayout(context);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams colLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        colLp.leftMargin = AndroidUtilities.dp(16);
        col.addView(metricBlock(context, "LOAD AVG", loadValue = new TextView(context)));
        LinearLayout.LayoutParams upLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        upLp.topMargin = AndroidUtilities.dp(14);
        col.addView(metricBlock(context, "UPTIME", uptimeValue = new TextView(context)), upLp);
        mid.addView(col, colLp);
        inner.addView(mid, midLp);

        // Footer: updated line
        updatedLine = new TextView(context);
        updatedLine.setTextSize(11f);
        updatedLine.setTextColor(cSub());
        updatedLine.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams updLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        updLp.topMargin = AndroidUtilities.dp(10);
        inner.addView(updatedLine, updLp);

        return card;
    }

    private View metricBlock(Context context, String caption, TextView valueView) {
        LinearLayout block = new LinearLayout(context);
        block.setOrientation(LinearLayout.VERTICAL);
        TextView cap = new TextView(context);
        cap.setText(caption);
        cap.setTextSize(11f);
        cap.setTextColor(cSub());
        cap.setTypeface(AndroidUtilities.getTypeface("fonts/rmedium.ttf"));
        block.addView(cap, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        valueView.setTextSize(20f);
        valueView.setTextColor(cText());
        valueView.setTypeface(AndroidUtilities.getTypeface("fonts/rmedium.ttf"));
        valueView.setText("–");
        LinearLayout.LayoutParams vLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        vLp.topMargin = AndroidUtilities.dp(2);
        block.addView(valueView, vLp);
        return block;
    }

    private FrameLayout buildResourcesCard(Context context) {
        FrameLayout card = card(context);
        LinearLayout inner = cardInner(context, card, 14, 14);

        ramRow = resourceRow(context, "Memory");
        swapRow = resourceRow(context, "Swap");
        diskRow = resourceRow(context, "Disk");

        inner.addView(ramRow, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        inner.addView(divider(context), lpTop(12));
        inner.addView(swapRow, lpTop(12));
        inner.addView(divider(context), lpTop(12));
        inner.addView(diskRow, lpTop(12));
        return card;
    }

    private ResourceRowView resourceRow(Context context, String title) {
        ResourceRowView row = new ResourceRowView(context, title);
        row.setAccent(ACCENT);
        row.setTextColor(cText());
        row.setSubColor(cSub());
        return row;
    }

    private FrameLayout buildHistoryCard(Context context) {
        FrameLayout card = card(context);
        LinearLayout inner = cardInner(context, card, 14, 12);

        LinearLayout head = new LinearLayout(context);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = new TextView(context);
        title.setText("Usage");
        title.setTextSize(13f);
        title.setTextColor(cSub());
        title.setTypeface(AndroidUtilities.getTypeface("fonts/rmedium.ttf"));
        head.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView range = new TextView(context);
        range.setText("last ~3 min");
        range.setTextSize(11f);
        range.setTextColor(cSub());
        head.addView(range);
        inner.addView(head, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        cpuChart = new MetricChartView(context);
        cpuChart.setAccent(ACCENT);
        cpuChart.setGridColor(gridColor());
        cpuChart.setLabelColor(cSub());
        LinearLayout.LayoutParams chartLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, AndroidUtilities.dp(120));
        chartLp.topMargin = AndroidUtilities.dp(8);
        inner.addView(cpuChart, chartLp);

        LinearLayout stats = new LinearLayout(context);
        stats.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams statsLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        statsLp.topMargin = AndroidUtilities.dp(10);
        statAvg = statCell(context, stats, "AVG");
        statMax = statCell(context, stats, "MAX");
        statMin = statCell(context, stats, "MIN");
        statCores = statCell(context, stats, "CORES");
        inner.addView(stats, statsLp);

        return card;
    }

    private TextView statCell(Context context, LinearLayout parent, String caption) {
        LinearLayout cell = new LinearLayout(context);
        cell.setOrientation(LinearLayout.VERTICAL);
        TextView cap = new TextView(context);
        cap.setText(caption);
        cap.setTextSize(10f);
        cap.setTextColor(cSub());
        cap.setGravity(Gravity.CENTER_HORIZONTAL);
        cell.addView(cap, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        TextView value = new TextView(context);
        value.setText("–");
        value.setTextSize(14f);
        value.setTextColor(cText());
        value.setTypeface(AndroidUtilities.getTypeface("fonts/rmedium.ttf"));
        value.setGravity(Gravity.CENTER_HORIZONTAL);
        cell.addView(value, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        parent.addView(cell, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return value;
    }

    private View buildStateCard(Context context) {
        FrameLayout card = card(context);
        LinearLayout inner = cardInner(context, card, 14, 14);
        inner.setGravity(Gravity.CENTER_HORIZONTAL);

        stateTitle = new TextView(context);
        stateTitle.setTextSize(14f);
        stateTitle.setTypeface(AndroidUtilities.getTypeface("fonts/rmedium.ttf"));
        stateTitle.setTextColor(cText());
        stateTitle.setGravity(Gravity.CENTER_HORIZONTAL);
        inner.addView(stateTitle, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        stateText = new TextView(context);
        stateText.setTextSize(12f);
        stateText.setTextColor(cSub());
        stateText.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams textLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        textLp.topMargin = AndroidUtilities.dp(4);
        inner.addView(stateText, textLp);

        stateAction = new TextView(context);
        stateAction.setTextSize(14f);
        stateAction.setTypeface(AndroidUtilities.getTypeface("fonts/rmedium.ttf"));
        stateAction.setTextColor(0xFFFFFFFF);
        stateAction.setGravity(Gravity.CENTER);
        stateAction.setBackgroundDrawable(pillDrawable(ACCENT, 10f));
        int pv = AndroidUtilities.dp(16);
        stateAction.setPadding(pv, AndroidUtilities.dp(9), pv, AndroidUtilities.dp(9));
        LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        btnLp.topMargin = AndroidUtilities.dp(10);
        btnLp.gravity = Gravity.CENTER_HORIZONTAL;
        inner.addView(stateAction, btnLp);
        stateAction.setOnClickListener(v -> {
            if (stateIsAuth) {
                StatusStorage.save(getParentActivity(), "", "");
                presentFragment(new StatusTokenEntryFragment(), true);
            } else {
                hideStateCard();
                fetchData();
            }
        });
        return card;
    }

    // ---------- view helpers ----------

    private FrameLayout card(Context context) {
        FrameLayout card = new FrameLayout(context);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(cCard());
        bg.setCornerRadius(AndroidUtilities.dp(16));
        bg.setStroke(AndroidUtilities.dp(1), cBorder());
        card.setBackgroundDrawable(bg);
        return card;
    }

    private LinearLayout cardInner(Context context, FrameLayout card, int padTopDp, int padBottomDp) {
        LinearLayout inner = new LinearLayout(context);
        inner.setOrientation(LinearLayout.VERTICAL);
        int p = AndroidUtilities.dp(16);
        inner.setPadding(p, AndroidUtilities.dp(padTopDp), p, AndroidUtilities.dp(padBottomDp));
        card.addView(inner, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return inner;
    }

    private TextView sectionLabel(Context context, String text) {
        TextView label = new TextView(context);
        label.setText(text);
        label.setTextSize(12f);
        label.setTextColor(cSub());
        label.setTypeface(AndroidUtilities.getTypeface("fonts/rmedium.ttf"));
        int p = AndroidUtilities.dp(4);
        label.setPadding(p, 0, p, AndroidUtilities.dp(8));
        return label;
    }

    private View divider(Context context) {
        View v = new View(context);
        v.setBackgroundColor(cBorder());
        v.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, AndroidUtilities.dp(1f) / 2)));
        return v;
    }

    private LinearLayout.LayoutParams lpTop(int dp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = AndroidUtilities.dp(dp);
        return lp;
    }

    private GradientDrawable dotDrawable(int color) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(color);
        return d;
    }

    private GradientDrawable pillDrawable(int color) {
        return pillDrawable(color, 20f);
    }

    private GradientDrawable pillDrawable(int color, float radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setCornerRadius(AndroidUtilities.dp(radiusDp));
        d.setColor(color);
        return d;
    }

    private int trackColor() {
        // Subtle track that works on both themes: mix of divider + transparent.
        return cBorder();
    }

    private int gridColor() {
        return cBorder();
    }

    // ---------- data ----------

    private void fetchData() {
        if (inFlight) {
            return;
        }
        inFlight = true;
        String url = StatusStorage.getUrl(getParentActivity());
        String token = StatusStorage.getToken(getParentActivity());
        if (client == null) {
            client = new StatusApiClient();
        }
        client.setToken(token);
        client.fetchStatus(url, new StatusApiClient.Callback() {
            @Override
            public void onSuccess(JSONObject body) {
                inFlight = false;
                StatusSnapshot snap = StatusSnapshot.fromJson(body);
                AndroidUtilities.runOnUIThread(() -> onSnapshot(snap));
            }

            @Override
            public void onError(String message, boolean authError) {
                inFlight = false;
                AndroidUtilities.runOnUIThread(() -> onFetchError(message, authError));
            }
        });
    }

    private void onSnapshot(StatusSnapshot s) {
        if (!s.ok) {
            onFetchError("bad response", false);
            return;
        }
        lastSuccessAt = SystemClock.elapsedRealtime();
        lastCores = s.cores;
        hideStateCard();
        setLive(true);

        cpuHist.push(s.cpuPct);
        ramHist.push(s.ramPct);
        swapHist.push(s.swapPct);
        diskHist.push(s.diskUsedPct);

        if (cpuRing != null) {
            cpuRing.animateTo(s.cpuPct);
        }
        if (loadValue != null) {
            loadValue.setText(String.format(Locale.US, "%.2f", s.load1));
        }
        if (uptimeValue != null) {
            uptimeValue.setText(StatusSnapshot.formatUptime(s.uptimeS));
        }
        if (updatedLine != null) {
            String time = new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date(s.ts * 1000L));
            updatedLine.setText("Updated " + time + "  ·  every 3s");
        }

        if (ramRow != null) {
            ramRow.setValue(s.ramPct, String.format(Locale.US, "%.1f / %.1f GB", s.ramUsedGb, s.ramTotalGb));
            ramRow.pushHistory(s.ramPct);
        }
        if (swapRow != null) {
            if (s.swapTotalGb > 0f) {
                swapRow.setValue(s.swapPct,
                        String.format(Locale.US, "%.1f / %.1f GB", s.swapUsedGb, s.swapTotalGb));
            } else {
                swapRow.setEmpty("No swap configured");
            }
            swapRow.pushHistory(s.swapPct);
        }
        if (diskRow != null) {
            diskRow.setValue(s.diskUsedPct,
                    String.format(Locale.US, "%.1f GB free of %.1f GB", s.diskFreeGb, s.diskTotalGb));
            diskRow.pushHistory(s.diskUsedPct);
        }

        if (cpuChart != null) {
            cpuChart.setData(cpuHist.snapshot());
        }
        updateStats();

        float worst = Math.max(s.cpuPct, Math.max(s.ramPct, s.diskUsedPct));
        if (worst >= 95f) {
            setStatus("Critical", COLOR_CRIT);
        } else if (worst >= 80f) {
            setStatus("Degraded", COLOR_WARN);
        } else {
            setStatus("Healthy", COLOR_OK);
        }
    }

    private void updateStats() {
        if (statAvg != null) {
            statAvg.setText(pct(cpuHist.avg()));
            statMax.setText(pct(cpuHist.max()));
            statMin.setText(pct(cpuHist.min()));
            statCores.setText(lastCores > 0 ? String.valueOf(lastCores) : "–");
        }
    }

    private static String pct(float v) {
        return String.format(Locale.US, "%d%%", Math.round(v));
    }

    private void onFetchError(String message, boolean authError) {
        stateIsAuth = authError;
        if (stateCard != null) {
            stateCard.setVisibility(View.VISIBLE);
            stateTitle.setText(authError ? "Authentication failed" : "Connection failed");
            stateTitle.setTextColor(authError ? COLOR_CRIT : cText());
            stateText.setText(authError
                    ? "The server rejected the token. Enter a valid Bearer <redacted> continue."
                    : ("Could not reach the server" + (message != null ? ": " + message : "") + "."));
            stateAction.setText(authError ? "Re-enter token" : "Retry");
        }
        if (lastSuccessAt == 0) {
            setStatus("Offline", COLOR_CRIT);
            setLive(false);
        } else {
            showStale();
        }
    }

    // ---------- states ----------

    private void setLoadingState() {
        setStatus("Connecting…", cSub());
        setLive(false);
        if (cpuRing != null) {
            cpuRing.setLoading();
        }
        if (ramRow != null) ramRow.setLoading();
        if (swapRow != null) swapRow.setLoading();
        if (diskRow != null) diskRow.setLoading();
        if (updatedLine != null) {
            updatedLine.setText("Waiting for first response…");
        }
    }

    private void setStatus(String text, int dotColor) {
        if (statusLabel != null) {
            statusLabel.setText(text);
        }
        if (statusDot != null) {
            statusDot.setBackgroundDrawable(dotDrawable(dotColor));
        }
    }

    private void setLive(boolean live) {
        if (livePill == null) {
            return;
        }
        if (live) {
            livePill.setVisibility(View.VISIBLE);
            livePill.setText("LIVE");
            livePill.setBackgroundDrawable(pillDrawable(COLOR_OK));
            startLivePulse();
        } else {
            livePill.setVisibility(View.INVISIBLE);
            stopLivePulse();
        }
    }

    private void showStale() {
        setStatus("Stale", COLOR_WARN);
        if (livePill != null) {
            livePill.setVisibility(View.VISIBLE);
            livePill.setText("STALE");
            livePill.setBackgroundDrawable(pillDrawable(COLOR_WARN));
            stopLivePulse();
        }
    }

    private void hideStateCard() {
        if (stateCard != null) {
            stateCard.setVisibility(View.GONE);
        }
    }

    private void startLivePulse() {
        if (livePulse != null || livePill == null || livePill.getVisibility() != View.VISIBLE) {
            return;
        }
        livePulse = ObjectAnimator.ofFloat(livePill, View.ALPHA, 1f, 0.35f, 1f);
        livePulse.setDuration(1600);
        livePulse.setInterpolator(new AccelerateDecelerateInterpolator());
        livePulse.setRepeatCount(ObjectAnimator.INFINITE);
        livePulse.start();
    }

    private void stopLivePulse() {
        if (livePulse != null) {
            livePulse.cancel();
            livePulse = null;
        }
        if (livePill != null) {
            livePill.setAlpha(1f);
        }
    }
}

/*
 * Nerdgram — Server Status Panel
 * Compact resource row: title + big percentage, animated rounded progress
 * bar, detail line and a mini sparkline of recent history.
 */
package ir.pouyatx.nerdgram.status;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;

import java.util.Locale;

public class ResourceRowView extends LinearLayout {

    private static final int COLOR_WARN = 0xFFFFB300;
    private static final int COLOR_CRIT = 0xFFEF5350;

    private final TextView titleView;
    private final TextView pctView;
    private final TextView detailView;
    private final BarView barView;
    private final MiniSparkView sparkView;

    private int accent = 0xFF2DD4BF;
    private int textColor = 0xFFFFFFFF;
    private int subColor = 0x99FFFFFF;
    private ValueAnimator barAnimator;
    private float barPct;

    public ResourceRowView(Context context, String title) {
        super(context);
        setOrientation(VERTICAL);

        LinearLayout header = new LinearLayout(context);
        header.setOrientation(HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        titleView = new TextView(context);
        titleView.setText(title);
        titleView.setTextSize(13f);
        titleView.setTypeface(AndroidUtilities.getTypeface("fonts/rmedium.ttf"));
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        header.addView(titleView, titleLp);

        pctView = new TextView(context);
        pctView.setText("–");
        pctView.setTextSize(20f);
        pctView.setTypeface(AndroidUtilities.getTypeface("fonts/rmedium.ttf"));
        pctView.setGravity(Gravity.END);
        header.addView(pctView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        addView(header, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        barView = new BarView(context);
        LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, AndroidUtilities.dp(8f));
        barLp.topMargin = AndroidUtilities.dp(8f);
        addView(barView, barLp);

        LinearLayout footer = new LinearLayout(context);
        footer.setOrientation(HORIZONTAL);
        footer.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams footerLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        footerLp.topMargin = AndroidUtilities.dp(6f);

        detailView = new TextView(context);
        detailView.setTextSize(12f);
        LinearLayout.LayoutParams detailLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        footer.addView(detailView, detailLp);

        sparkView = new MiniSparkView(context);
        footer.addView(sparkView, new LinearLayout.LayoutParams(
                AndroidUtilities.dp(72f), AndroidUtilities.dp(28f)));
        addView(footer, footerLp);

        applyColors();
    }

    public void setAccent(int color) {
        accent = color;
        applyColors();
    }

    public void setTextColor(int color) {
        textColor = color;
        applyColors();
    }

    public void setSubColor(int color) {
        subColor = color;
        applyColors();
    }

    private void applyColors() {
        titleView.setTextColor(subColor);
        pctView.setTextColor(textColor);
        detailView.setTextColor(subColor);
        barView.setColors(accent);
        sparkView.setAccent(accent);
    }

    private int semanticColor(float pct) {
        if (pct >= 95f) return COLOR_CRIT;
        if (pct >= 80f) return COLOR_WARN;
        return textColor;
    }

    /** Normal update: percentage, detail text, animated bar. */
    public void setValue(float pct, String detail) {
        float v = Math.max(0f, Math.min(100f, pct));
        pctView.setText(String.format(Locale.US, "%d%%", Math.round(v)));
        pctView.setTextColor(semanticColor(v));
        detailView.setText(detail == null ? "" : detail);
        animateBarTo(v);
    }

    /** Empty state (e.g. no swap on server): dash, no bar, cleared sparkline. */
    public void setEmpty(String detail) {
        pctView.setText("–");
        pctView.setTextColor(subColor);
        detailView.setText(detail == null ? "" : detail);
        animateBarTo(0f);
        sparkView.clear();
    }

    public void pushHistory(float pct) {
        sparkView.push(Math.max(0f, Math.min(100f, pct)));
    }

    public void setLoading() {
        pctView.setText("–");
        pctView.setTextColor(subColor);
        detailView.setText("");
        animateBarTo(0f);
        sparkView.clear();
    }

    private void animateBarTo(float pct) {
        if (barAnimator != null) {
            barAnimator.cancel();
        }
        float from = barPct;
        barPct = pct;
        if (Math.abs(from - pct) < 0.1f) {
            barView.setProgress(pct);
            return;
        }
        barAnimator = ValueAnimator.ofFloat(from, pct);
        barAnimator.setDuration(600);
        barAnimator.setInterpolator(new DecelerateInterpolator());
        barAnimator.addUpdateListener(a -> barView.setProgress((float) a.getAnimatedValue()));
        barAnimator.start();
    }

    @Override
    protected void onDetachedFromWindow() {
        if (barAnimator != null) {
            barAnimator.cancel();
        }
        super.onDetachedFromWindow();
    }

    /** Rounded progress bar with a subtle track. */
    private static final class BarView extends View {
        private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private float progress; // 0..100
        private int accent = 0xFF2DD4BF;

        BarView(Context context) {
            super(context);
            trackPaint.setColor(0x14000000);
            barPaint.setColor(accent);
        }

        void setColors(int accent) {
            this.accent = accent;
            barPaint.setColor(accent);
            invalidate();
        }

        void setProgress(float pct) {
            progress = Math.max(0f, Math.min(100f, pct));
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float r = getHeight() / 2f;
            rect.set(0, 0, getWidth(), getHeight());
            canvas.drawRoundRect(rect, r, r, trackPaint);
            float bw = getWidth() * progress / 100f;
            if (bw > 0.5f) {
                rect.set(0, 0, Math.max(bw, r * 2f), getHeight());
                canvas.drawRoundRect(rect, r, r, barPaint);
            }
        }
    }

    /** Tiny sparkline of the last ~40 samples. */
    private static final class MiniSparkView extends View {
        private static final int CAP = 40;
        private final float[] data = new float[CAP];
        private int count;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();

        MiniSparkView(Context context) {
            super(context);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(AndroidUtilities.dp(1.5f));
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setColor(0xFF2DD4BF);
        }

        void setAccent(int color) {
            paint.setColor(color);
            invalidate();
        }

        void push(float v) {
            if (count < CAP) {
                data[count++] = v;
            } else {
                System.arraycopy(data, 1, data, 0, CAP - 1);
                data[CAP - 1] = v;
            }
            invalidate();
        }

        void clear() {
            count = 0;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            if (count < 2) {
                return;
            }
            float w = getWidth();
            float h = getHeight();
            float pad = AndroidUtilities.dp(2f);
            path.reset();
            for (int i = 0; i < count; i++) {
                float x = pad + (w - pad * 2f) * i / (count - 1);
                float y = pad + (h - pad * 2f) * (1f - data[i] / 100f);
                if (i == 0) {
                    path.moveTo(x, y);
                } else {
                    path.lineTo(x, y);
                }
            }
            canvas.drawPath(path, paint);
        }
    }
}

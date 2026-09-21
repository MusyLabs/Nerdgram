/*
 * Nerdgram — Server Status Panel
 * 3x-ui style circular gauge: 270° arc with rounded caps, green→yellow→red
 * gradient coloring, big monospace percentage in the middle, optional pulse
 * glow when the value is high. Self-contained View, no dependencies.
 */
package ir.pouyatx.nerdgram.status;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import org.telegram.messenger.AndroidUtilities;

import java.util.Locale;

public class StatusGaugeView extends View {

    private static final int START_ANGLE = 135;   // degrees, canvas angles
    private static final int SWEEP_ANGLE = 270;   // 270° arc, gap at the bottom

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint progressPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint valuePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint subPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF arcRect = new RectF();

    private final int colorGreen = 0xFF43A047; // 3x-ui green
    private final int colorYellow = 0xFFFDD835;
    private final int colorRed = 0xFFE53935;

    private int trackColor = 0x22FFFFFF;
    private int textColor = 0xFFFFFFFF;
    private int subTextColor = 0x99FFFFFF;

    private float targetPct;      // 0..100
    private float animatedPct;    // 0..100 (what is drawn)
    private String subLabel = "";

    private boolean pulse;
    private ValueAnimator pulseAnim;
    private ValueAnimator progressAnim;
    private float glowAlpha;

    private Typeface monoTypeface;

    public StatusGaugeView(Context context) {
        super(context);
        init();
    }

    private void init() {
        try {
            monoTypeface = AndroidUtilities.getTypeface(AndroidUtilities.TYPEFACE_ROBOTO_MONO);
        } catch (Throwable ignore) {
            monoTypeface = Typeface.MONOSPACE;
        }

        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setStrokeCap(Paint.Cap.ROUND);

        progressPaint.setStyle(Paint.Style.STROKE);
        progressPaint.setStrokeCap(Paint.Cap.ROUND);

        glowPaint.setStyle(Paint.Style.STROKE);
        glowPaint.setStrokeCap(Paint.Cap.ROUND);

        valuePaint.setTypeface(monoTypeface);
        valuePaint.setTextAlign(Paint.Align.CENTER);

        subPaint.setTypeface(monoTypeface);
        subPaint.setTextAlign(Paint.Align.CENTER);

        setWillNotDraw(false);
    }

    public void setColors(int track, int text, int subText) {
        trackColor = track;
        textColor = text;
        subTextColor = subText;
        invalidate();
    }

    /** Sets a value without animation (initial fill). */
    public void setProgress(float pct, String subLabel) {
        this.targetPct = clamp(pct);
        this.subLabel = subLabel == null ? "" : subLabel;
        this.animatedPct = this.targetPct;
        updatePulse();
        invalidate();
    }

    /** Animates the gauge to a new value. */
    public void animateTo(float pct, String subLabel) {
        this.targetPct = clamp(pct);
        this.subLabel = subLabel == null ? "" : subLabel;
        float from = animatedPct;
        float to = targetPct;
        updatePulse();
        if (progressAnim != null) {
            progressAnim.cancel();
            progressAnim = null;
        }
        if (Math.abs(to - from) < 0.01f) {
            invalidate();
            return;
        }
        progressAnim = ValueAnimator.ofFloat(from, to);
        progressAnim.setDuration(600L);
        progressAnim.setInterpolator(new DecelerateInterpolator());
        progressAnim.addUpdateListener(a -> {
            animatedPct = (float) a.getAnimatedValue();
            invalidate();
        });
        progressAnim.start();
    }

    private void updatePulse() {
        boolean shouldPulse = targetPct >= 90f;
        if (shouldPulse == pulse) {
            return;
        }
        pulse = shouldPulse;
        if (pulseAnim != null) {
            pulseAnim.cancel();
            pulseAnim = null;
        }
        if (pulse) {
            pulseAnim = ValueAnimator.ofFloat(0f, 1f);
            pulseAnim.setDuration(1100L);
            pulseAnim.setRepeatCount(ValueAnimator.INFINITE);
            pulseAnim.setRepeatMode(ValueAnimator.REVERSE);
            pulseAnim.addUpdateListener(a -> {
                glowAlpha = (float) a.getAnimatedValue();
                invalidate();
            });
            pulseAnim.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationCancel(Animator animation) {
                    glowAlpha = 0f;
                }
            });
            pulseAnim.start();
        } else {
            glowAlpha = 0f;
            invalidate();
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (progressAnim != null) {
            progressAnim.cancel();
        }
        if (pulseAnim != null) {
            pulseAnim.cancel();
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getMeasuredWidth();
        float h = getMeasuredHeight();
        float cx = w / 2f;
        float cy = h / 2f;

        float stroke = AndroidUtilities.dp(8f);
        float radius = Math.min(w, h) / 2f - stroke / 2f - AndroidUtilities.dp(2f);

        arcRect.set(cx - radius, cy - radius, cx + radius, cy + radius);

        // track
        trackPaint.setColor(trackColor);
        trackPaint.setStrokeWidth(stroke);
        canvas.drawArc(arcRect, START_ANGLE, SWEEP_ANGLE, false, trackPaint);

        int color = colorFor(animatedPct);

        // glow (only when pulsing)
        if (glowAlpha > 0f && isHardwareAccelerated()) {
            glowPaint.setColor(color);
            glowPaint.setAlpha((int) (120f * glowAlpha));
            glowPaint.setStrokeWidth(stroke * 2.2f);
            glowPaint.setMaskFilter(new BlurMaskFilter(AndroidUtilities.dp(6f), BlurMaskFilter.Blur.NORMAL));
            canvas.drawArc(arcRect, START_ANGLE, SWEEP_ANGLE * (animatedPct / 100f), false, glowPaint);
            glowPaint.setMaskFilter(null);
        }

        // progress arc with 3-stop gradient green -> yellow -> red along the sweep
        float sweep = SWEEP_ANGLE * (animatedPct / 100f);
        if (sweep > 0.5f) {
            int startColor = colorFor(0f);
            int midColor = colorFor(50f);
            int endColor = colorFor(100f);
            // per-dab gradient: draw in 3 segments so colors track the value position
            progressPaint.setStrokeWidth(stroke);
            drawSegmentedArc(canvas, arcRect, START_ANGLE, sweep, startColor, midColor, endColor, progressPaint);
        }

        // center text: big mono value with % sign, color-coded by threshold
        // (green <60, yellow 60-85, red >85) to match the 3x-ui panel
        String valueText = String.format(Locale.US, "%.1f%%", animatedPct);
        valuePaint.setColor(colorForValue(animatedPct));
        valuePaint.setTextSize(AndroidUtilities.dp(22f));
        android.graphics.Paint.FontMetrics fm = valuePaint.getFontMetrics();
        float textY = cy - (fm.ascent + fm.descent) / 2f;
        if (subLabel != null && subLabel.length() > 0) {
            textY -= AndroidUtilities.dp(7f);
        }
        canvas.drawText(valueText, cx, textY, valuePaint);

        if (subLabel != null && subLabel.length() > 0) {
            subPaint.setColor(subTextColor);
            subPaint.setTextSize(AndroidUtilities.dp(11f));
            float maxWidth = w - AndroidUtilities.dp(16f);
            CharSequence shown = subLabel;
            if (subPaint.measureText(subLabel) > maxWidth) {
                shown = android.text.TextUtils.ellipsize(subLabel, new android.text.TextPaint(subPaint), maxWidth, android.text.TextUtils.TruncateAt.END);
            }
            canvas.drawText(shown.toString(), cx, cy + AndroidUtilities.dp(20f), subPaint);
        }
    }

    /** Draws the arc in up to 3 segments so the gradient follows position, not time. */
    private void drawSegmentedArc(Canvas canvas, RectF rect, float startDeg, float sweepDeg,
                                  int c0, int c1, int c2, Paint paint) {
        float p = sweepDeg / (float) SWEEP_ANGLE; // 0..1 of full gauge
        float a0 = startDeg;
        if (p <= 0.5f) {
            paint.setColor(lerpColor(c0, c1, p / 0.5f));
            canvas.drawArc(rect, a0, sweepDeg, false, paint);
            return;
        }
        // first half (green -> yellow)
        paint.setColor(c1);
        canvas.drawArc(rect, a0, SWEEP_ANGLE * 0.5f, false, paint);
        // second half (yellow -> red) only as far as the value goes
        float remain = sweepDeg - SWEEP_ANGLE * 0.5f;
        float t = remain / (SWEEP_ANGLE * 0.5f);
        paint.setColor(lerpColor(c1, c2, t));
        canvas.drawArc(rect, a0 + SWEEP_ANGLE * 0.5f, remain, false, paint);
    }

    private int colorFor(float pct) {
        if (pct < 60f) {
            return lerpColor(colorGreen, colorYellow, pct / 60f);
        }
        if (pct < 85f) {
            return lerpColor(colorYellow, colorRed, (pct - 60f) / 25f);
        }
        return colorRed;
    }

    private static int lerpColor(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int ar = Color.red(a), ag = Color.green(a), ab = Color.blue(a);
        int br = Color.red(b), bg = Color.green(b), bb = Color.blue(b);
        return Color.rgb((int) (ar + (br - ar) * t), (int) (ag + (bg - ag) * t), (int) (ab + (bb - ab) * t));
    }

    private static float clamp(float v) {
        return v < 0f ? 0f : (Math.min(v, 100f));
    }

    /** Same semantic thresholds as the CPU sparkline threshold line. */
    public static int colorForValue(float pct) {
        if (pct < 60f) return 0xFF43A047;
        if (pct < 85f) return 0xFFFDD835;
        return 0xFFE53935;
    }
}

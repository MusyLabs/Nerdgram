/*
 * Nerdgram — Server Status Panel
 * Hero CPU ring: 270° arc with rounded caps, animated value, big centered
 * percentage with a small label underneath. Progress takes a semantic color
 * (accent → amber → red) based on the target value.
 */
package ir.pouyatx.nerdgram.status;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import org.telegram.messenger.AndroidUtilities;

import java.util.Locale;

public class StatusRingView extends View {

    private static final float START_ANGLE = 135f;
    private static final float SWEEP_ANGLE = 270f;

    private static final int COLOR_WARN = 0xFFFFB300;
    private static final int COLOR_CRIT = 0xFFEF5350;

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint progressPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint valuePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF arcRect = new RectF();

    private int accentColor = 0xFF2DD4BF;
    private float animatedPct;
    private float targetPct;
    private boolean hasValue;
    private ValueAnimator animator;
    private String label = "CPU";

    public StatusRingView(Context context) {
        super(context);
        float stroke = AndroidUtilities.dp(13f);
        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setStrokeWidth(stroke);
        trackPaint.setStrokeCap(Paint.Cap.ROUND);
        trackPaint.setColor(0x14000000);
        progressPaint.setStyle(Paint.Style.STROKE);
        progressPaint.setStrokeWidth(stroke);
        progressPaint.setStrokeCap(Paint.Cap.ROUND);
        progressPaint.setColor(accentColor);
        valuePaint.setTextAlign(Paint.Align.CENTER);
        valuePaint.setTypeface(AndroidUtilities.getTypeface("fonts/rmedium.ttf"));
        valuePaint.setTextSize(AndroidUtilities.dp(30f));
        valuePaint.setColor(0xFFFFFFFF);
        labelPaint.setTextAlign(Paint.Align.CENTER);
        labelPaint.setTextSize(AndroidUtilities.dp(11f));
        labelPaint.setColor(0x99000000);
    }

    public void setAccentColor(int color) {
        accentColor = color;
        progressPaint.setColor(semanticColor(targetPct));
        invalidate();
    }

    public void setTrackColor(int color) {
        trackPaint.setColor(color);
        invalidate();
    }

    public void setTextColor(int color) {
        valuePaint.setColor(color);
        invalidate();
    }

    public void setLabelColor(int color) {
        labelPaint.setColor(color);
        invalidate();
    }

    public void setLabel(String label) {
        this.label = label;
        invalidate();
    }

    /** Animated transition to a new percentage (0..100). */
    public void animateTo(float pct) {
        float next = clamp(pct);
        targetPct = next;
        hasValue = true;
        progressPaint.setColor(semanticColor(next));
        if (animator != null) {
            animator.cancel();
        }
        float from = animatedPct;
        if (Math.abs(from - next) < 0.05f) {
            animatedPct = next;
            invalidate();
            return;
        }
        animator = ValueAnimator.ofFloat(from, next);
        animator.setDuration(650);
        animator.setInterpolator(new DecelerateInterpolator());
        animator.addUpdateListener(a -> {
            animatedPct = (float) a.getAnimatedValue();
            invalidate();
        });
        animator.start();
    }

    /** Loading state: no value yet. */
    public void setLoading() {
        hasValue = false;
        targetPct = 0f;
        animatedPct = 0f;
        if (animator != null) {
            animator.cancel();
        }
        invalidate();
    }

    private static float clamp(float v) {
        if (v < 0f) return 0f;
        if (v > 100f) return 100f;
        return v;
    }

    private int semanticColor(float pct) {
        if (pct >= 95f) return COLOR_CRIT;
        if (pct >= 80f) return COLOR_WARN;
        return accentColor;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float pad = AndroidUtilities.dp(10f) + trackPaint.getStrokeWidth() / 2f;
        arcRect.set(pad, pad, getWidth() - pad, getHeight() - pad);

        canvas.drawArc(arcRect, START_ANGLE, SWEEP_ANGLE, false, trackPaint);
        if (hasValue && animatedPct > 0.05f) {
            canvas.drawArc(arcRect, START_ANGLE, SWEEP_ANGLE * animatedPct / 100f, false, progressPaint);
        }

        float cx = getWidth() / 2f;
        String value = hasValue ? String.format(Locale.US, "%d%%", Math.round(animatedPct)) : "–";
        Paint.FontMetrics fm = valuePaint.getFontMetrics();
        float valueH = fm.descent - fm.ascent;
        float cy = getHeight() / 2f - AndroidUtilities.dp(4f);
        canvas.drawText(value, cx, cy + valueH / 2f - fm.descent, valuePaint);
        if (label != null) {
            canvas.drawText(label, cx, cy + valueH / 2f + AndroidUtilities.dp(16f), labelPaint);
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        if (animator != null) {
            animator.cancel();
        }
        super.onDetachedFromWindow();
    }
}

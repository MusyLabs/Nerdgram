/*
 * Nerdgram — Server Status Panel
 * Lightweight CPU sparkline: 60-point rolling buffer, filled area + line,
 * current-value dot, subtle 80% warning line. 3x-ui style.
 */
package ir.pouyatx.nerdgram.status;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.view.View;

import org.telegram.messenger.AndroidUtilities;

public class CpuSparklineView extends View {

    private static final int CAPACITY = 60;

    private final float[] values = new float[CAPACITY];
    private int count;
    private int head; // next write index (ring buffer)

    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint thresholdPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();

    private int accentColor = 0xFF2196F3; // 3x-ui blue
    private int gridColor = 0x14FFFFFF;
    private int textColor = 0x88FFFFFF;
    private int warnColor = 0x66E53935;

    private Typeface monoTypeface;

    public CpuSparklineView(Context context) {
        super(context);
        init();
    }

    private void init() {
        try {
            monoTypeface = AndroidUtilities.getTypeface(AndroidUtilities.TYPEFACE_ROBOTO_MONO);
        } catch (Throwable ignore) {
            monoTypeface = Typeface.MONOSPACE;
        }
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(AndroidUtilities.dp(2f));
        linePaint.setStrokeJoin(Paint.Join.ROUND);
        linePaint.setStrokeCap(Paint.Cap.ROUND);

        fillPaint.setStyle(Paint.Style.FILL);

        dotPaint.setStyle(Paint.Style.FILL);

        gridPaint.setStyle(Paint.Style.STROKE);
        gridPaint.setStrokeWidth(AndroidUtilities.dp(1f));

        thresholdPaint.setStyle(Paint.Style.STROKE);
        thresholdPaint.setStrokeWidth(AndroidUtilities.dp(1f));
        thresholdPaint.setPathEffect(new android.graphics.DashPathEffect(new float[]{AndroidUtilities.dp(4f), AndroidUtilities.dp(4f)}, 0f));

        labelPaint.setTypeface(monoTypeface);
        labelPaint.setTextSize(AndroidUtilities.dp(9f));
        labelPaint.setTextAlign(Paint.Align.LEFT);

        setWillNotDraw(false);
    }

    public void setColors(int accent, int grid, int text) {
        this.accentColor = accent;
        this.gridColor = grid;
        this.textColor = text;
        invalidate();
    }

    public void clear() {
        count = 0;
        head = 0;
        invalidate();
    }

    /** Push a new CPU percentage (0..100) into the rolling window. */
    public void pushValue(float pct) {
        if (pct < 0f) pct = 0f;
        if (pct > 100f) pct = 100f;
        values[head] = pct;
        head = (head + 1) % CAPACITY;
        if (count < CAPACITY) {
            count++;
        }
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getMeasuredWidth();
        float h = getMeasuredHeight();
        float padT = AndroidUtilities.dp(6f);
        float padB = AndroidUtilities.dp(14f);
        float padL = AndroidUtilities.dp(2f);
        float plotH = h - padT - padB;
        float plotW = w - padL * 2f;

        // grid: 25/50/75%
        gridPaint.setColor(gridColor);
        for (int i = 1; i <= 3; i++) {
            float gy = padT + plotH - plotH * (i * 0.25f);
            canvas.drawLine(padL, gy, w - padL, gy, gridPaint);
        }

        // 80% warning line
        float wy = padT + plotH - plotH * 0.8f;
        thresholdPaint.setColor(warnColor);
        canvas.drawLine(padL, wy, w - padL, wy, thresholdPaint);

        if (count == 0) {
            return;
        }

        // build path oldest -> newest
        path.reset();
        float step = plotW / (float) (CAPACITY - 1);
        float startPad = plotW * (CAPACITY - count) / (float) (CAPACITY - 1);
        int idx = (head - count + CAPACITY) % CAPACITY;
        float lastX = 0f, lastY = 0f;
        for (int i = 0; i < count; i++) {
            float x = padL + startPad + step * (CAPACITY - CAPACITY + i) * (count == CAPACITY ? 1f : 1f) - (count == CAPACITY ? 0f : 0f);
            // simpler: x follows index within visible window, right-aligned
            x = padL + startPad + step * i;
            float v = values[(idx + i) % CAPACITY];
            float y = padT + plotH - (v / 100f) * plotH;
            if (i == 0) {
                path.moveTo(x, y);
            } else {
                path.lineTo(x, y);
            }
            lastX = x;
            lastY = y;
        }

        // filled area
        fillPaint.setColor(accentColor);
        fillPaint.setAlpha(0x22);
        Path areaPath = new Path(path);
        areaPath.lineTo(lastX, padT + plotH);
        areaPath.lineTo(padL + startPad, padT + plotH);
        areaPath.close();
        canvas.drawPath(areaPath, fillPaint);

        // line
        linePaint.setColor(accentColor);
        canvas.drawPath(path, linePaint);

        // current value dot
        dotPaint.setColor(accentColor);
        canvas.drawCircle(lastX, lastY, AndroidUtilities.dp(3f), dotPaint);
        dotPaint.setColor(0xFFFFFFFF);
        dotPaint.setAlpha(0xCC);
        canvas.drawCircle(lastX, lastY, AndroidUtilities.dp(1.2f), dotPaint);
        dotPaint.setAlpha(0xFF);

        // "80%" label at the warning line
        labelPaint.setColor(textColor);
        canvas.drawText("80%", padL + AndroidUtilities.dp(2f), wy - AndroidUtilities.dp(3f), labelPaint);
    }
}

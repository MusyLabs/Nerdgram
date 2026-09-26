/*
 * Nerdgram — Server Status Panel
 * Smooth area chart for a percentage metric (fixed 0..100 scale, so the
 * chart never rescales and jitters). Cubic-smoothed line, accent gradient
 * fill, subtle gridlines and a relative time axis (-3m … now).
 */
package ir.pouyatx.nerdgram.status;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.view.View;

import org.telegram.messenger.AndroidUtilities;

public class MetricChartView extends View {

    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path linePath = new Path();
    private final Path fillPath = new Path();

    private float[] values = new float[0];
    private int accent = 0xFF2DD4BF;
    private int gridColor = 0x14000000;
    private int labelColor = 0x99000000;

    private static final String[] TIME_LABELS = {"-3m", "-2m", "-1m", "now"};

    public MetricChartView(Context context) {
        super(context);
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(AndroidUtilities.dp(2f));
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        linePaint.setStrokeJoin(Paint.Join.ROUND);
        linePaint.setColor(accent);
        fillPaint.setStyle(Paint.Style.FILL);
        gridPaint.setStyle(Paint.Style.STROKE);
        gridPaint.setStrokeWidth(AndroidUtilities.dp(1f));
        labelPaint.setTextSize(AndroidUtilities.dp(10f));
        labelPaint.setTextAlign(Paint.Align.CENTER);
        dotPaint.setStyle(Paint.Style.FILL);
        dotPaint.setColor(accent);
        applyColors();
    }

    public void setAccent(int color) {
        accent = color;
        applyColors();
        invalidate();
    }

    public void setGridColor(int color) {
        gridColor = color;
        applyColors();
        invalidate();
    }

    public void setLabelColor(int color) {
        labelColor = color;
        applyColors();
        invalidate();
    }

    private void applyColors() {
        linePaint.setColor(accent);
        dotPaint.setColor(accent);
        gridPaint.setColor(gridColor);
        labelPaint.setColor(labelColor);
    }

    public void setData(float[] values) {
        this.values = values == null ? new float[0] : values;
        invalidate();
    }

    public void clear() {
        values = new float[0];
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }

        float padL = AndroidUtilities.dp(4f);
        float padR = AndroidUtilities.dp(4f);
        float padT = AndroidUtilities.dp(8f);
        float padB = AndroidUtilities.dp(18f);
        float chartW = w - padL - padR;
        float chartH = h - padT - padB;
        if (chartW <= 0 || chartH <= 0) {
            return;
        }

        // Gridlines at 25 / 50 / 75.
        for (int g = 1; g <= 3; g++) {
            float y = padT + chartH * g / 4f;
            canvas.drawLine(padL, y, padL + chartW, y, gridPaint);
        }

        // Time axis labels.
        Paint.FontMetrics fm = labelPaint.getFontMetrics();
        float labelY = padT + chartH + (padB + (fm.descent - fm.ascent)) / 2f - fm.descent;
        for (int i = 0; i < TIME_LABELS.length; i++) {
            float x = padL + chartW * i / (TIME_LABELS.length - 1);
            canvas.drawText(TIME_LABELS[i], x, labelY, labelPaint);
        }

        int n = values.length;
        if (n < 2) {
            return;
        }

        float[] xs = new float[n];
        float[] ys = new float[n];
        for (int i = 0; i < n; i++) {
            float v = values[i];
            if (v < 0f) v = 0f;
            if (v > 100f) v = 100f;
            xs[i] = padL + chartW * i / (n - 1);
            ys[i] = padT + chartH * (1f - v / 100f);
        }

        // Smooth line (cubic through midpoints).
        linePath.reset();
        linePath.moveTo(xs[0], ys[0]);
        for (int i = 0; i < n - 1; i++) {
            float cx = (xs[i] + xs[i + 1]) / 2f;
            linePath.cubicTo(cx, ys[i], cx, ys[i + 1], xs[i + 1], ys[i + 1]);
        }

        // Area fill under the same curve.
        fillPath.reset();
        fillPath.addPath(linePath);
        fillPath.lineTo(xs[n - 1], padT + chartH);
        fillPath.lineTo(xs[0], padT + chartH);
        fillPath.close();
        fillPaint.setShader(new LinearGradient(0, padT, 0, padT + chartH,
                (accent & 0x00FFFFFF) | 0x52000000,
                (accent & 0x00FFFFFF) | 0x00000000,
                Shader.TileMode.CLAMP));
        canvas.drawPath(fillPath, fillPaint);
        canvas.drawPath(linePath, linePaint);

        // Latest-value dot.
        canvas.drawCircle(xs[n - 1], ys[n - 1], AndroidUtilities.dp(3f), dotPaint);
    }
}

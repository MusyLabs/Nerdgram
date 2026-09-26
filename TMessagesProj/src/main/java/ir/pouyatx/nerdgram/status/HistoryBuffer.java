/*
 * Nerdgram — Server Status Panel
 * Fixed-capacity rolling buffer of float samples with avg/max/min.
 * Samples are stored oldest → newest logically; no allocations on push.
 */
package ir.pouyatx.nerdgram.status;

public final class HistoryBuffer {

    private final float[] data;
    private int head;   // next write index
    private int count;  // samples stored (<= data.length)

    public HistoryBuffer(int capacity) {
        data = new float[Math.max(8, capacity)];
    }

    public void push(float v) {
        data[head] = v;
        head = (head + 1) % data.length;
        if (count < data.length) {
            count++;
        }
    }

    public int size() {
        return count;
    }

    public void clear() {
        head = 0;
        count = 0;
    }

    private float valueAt(int logicalIndex) {
        int start = (head - count + data.length) % data.length;
        return data[(start + logicalIndex) % data.length];
    }

    /** Oldest → newest copy, for charting. */
    public float[] snapshot() {
        float[] out = new float[count];
        for (int i = 0; i < count; i++) {
            out[i] = valueAt(i);
        }
        return out;
    }

    public float avg() {
        if (count == 0) {
            return 0f;
        }
        float sum = 0f;
        for (int i = 0; i < count; i++) {
            sum += valueAt(i);
        }
        return sum / count;
    }

    public float max() {
        float m = 0f;
        for (int i = 0; i < count; i++) {
            float v = valueAt(i);
            if (v > m) {
                m = v;
            }
        }
        return m;
    }

    public float min() {
        if (count == 0) {
            return 0f;
        }
        float m = Float.MAX_VALUE;
        for (int i = 0; i < count; i++) {
            float v = valueAt(i);
            if (v < m) {
                m = v;
            }
        }
        return m;
    }
}

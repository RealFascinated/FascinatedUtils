package cc.fascinated.fascinatedutils.common.timing;

import java.util.Arrays;

public class FrameCounter {
    private static final FrameCounter INSTANCE = new FrameCounter();
    private static final int INITIAL_CAPACITY = 1024; // must be a power of two, so indices wrap with a mask
    // Samples live in parallel ring buffers so a frame allocates nothing.
    private long[] timestamps = new long[INITIAL_CAPACITY];
    private long[] deltas = new long[INITIAL_CAPACITY];
    private int oldestIndex;
    private int sampleCount;
    private final long smoothWindow = 500_000_000L; // 0.5 seconds in nanoseconds
    private final long windowNanos = 30_000_000_000L;   // 30 seconds in nanoseconds, so 0.1% low averages more than one frame
    private final long maxFrameDeltaNanos = 1_000_000_000L; // longer gaps (minimized, loading, alt-tab) are not real frames
    private final long updateIntervalNanos = 500_000_000L; // 0.5 seconds in nanoseconds
    private long lastFrameTime = -1;
    private long lastUpdateTime = 0;
    private double cachedSmoothFps = 0;
    private double cachedOnePercentLowFps = 0;
    private double cachedPointOnePercentLowFps = 0;
    private long[] sortedDeltaScratch = new long[0];

    public static FrameCounter getInstance() {
        return FrameCounter.INSTANCE;
    }

    public synchronized void onFrame() {
        onFrame(System.nanoTime());
    }

    synchronized void onFrame(long now) {
        if (this.lastFrameTime != -1) {
            long delta = now - this.lastFrameTime;
            if (delta <= this.maxFrameDeltaNanos) {
                this.addSample(now, delta);
            }
        }
        this.lastFrameTime = now;

        while (this.sampleCount > 0 && now - this.timestamps[this.oldestIndex] > this.windowNanos) {
            this.oldestIndex = this.ringIndex(1);
            this.sampleCount--;
        }

        // Throttle stat computation
        if (now - this.lastUpdateTime >= this.updateIntervalNanos) {
            this.lastUpdateTime = now;
            if (this.sampleCount > 0) {
                if (this.sortedDeltaScratch.length < sampleCount) {
                    this.sortedDeltaScratch = new long[sampleCount * 2];
                }
                for (int offset = 0; offset < sampleCount; offset++) {
                    this.sortedDeltaScratch[offset] = this.deltas[this.ringIndex(offset)];
                }
                Arrays.sort(this.sortedDeltaScratch, 0, sampleCount);
                this.cachedOnePercentLowFps = this.computePercentileLow(1.0, sampleCount);
                this.cachedPointOnePercentLowFps = this.computePercentileLow(0.1, sampleCount);
                this.cachedSmoothFps = this.computeSmoothFpsFromRecentFrames(now);
            }
            else {
                this.cachedOnePercentLowFps = this.cachedPointOnePercentLowFps = this.cachedSmoothFps = 0;
            }
        }
    }

    private void addSample(long timestamp, long delta) {
        if (this.sampleCount == this.timestamps.length) {
            this.grow();
        }
        int index = this.ringIndex(this.sampleCount);
        this.timestamps[index] = timestamp;
        this.deltas[index] = delta;
        this.sampleCount++;
    }

    private int ringIndex(int offset) {
        return (this.oldestIndex + offset) & (this.timestamps.length - 1);
    }

    private void grow() {
        long[] grownTimestamps = new long[this.timestamps.length * 2];
        long[] grownDeltas = new long[grownTimestamps.length];
        for (int offset = 0; offset < this.sampleCount; offset++) {
            grownTimestamps[offset] = this.timestamps[this.ringIndex(offset)];
            grownDeltas[offset] = this.deltas[this.ringIndex(offset)];
        }
        this.timestamps = grownTimestamps;
        this.deltas = grownDeltas;
        this.oldestIndex = 0;
    }

    private double computeSmoothFpsFromRecentFrames(long now) {
        long recentTotalNanos = 0;
        int recentCount = 0;
        for (int offset = this.sampleCount - 1; offset >= 0; offset--) {
            int index = this.ringIndex(offset);
            if (now - this.timestamps[index] > this.smoothWindow) {
                break; // samples are in time order, so everything older is outside the window too
            }
            recentTotalNanos += this.deltas[index];
            recentCount++;
        }

        if (recentCount == 0) {
            return 0;
        }

        double avgDelta = (double) recentTotalNanos / recentCount;
        return 1_000_000_000.0 / avgDelta;
    }

    public synchronized int getSmoothFps() {
        return (int) Math.round(this.cachedSmoothFps);
    }

    public synchronized int getOnePercentLowFps() {
        return (int) Math.round(this.cachedOnePercentLowFps);
    }

    public synchronized int getPointOnePercentLowFps() {
        return (int) Math.round(this.cachedPointOnePercentLowFps);
    }

    private double computePercentileLow(double percent, int sampleCount) {
        int count = Math.max(1, (int) Math.ceil(sampleCount * (percent / 100.0)));
        long sum = 0;
        for (int index = 0; index < count; index++) {
            sum += this.sortedDeltaScratch[sampleCount - 1 - index]; // slowest frames are at the end of the ascending sort
        }
        double avgDelta = sum / (double) count;
        return 1_000_000_000.0 / avgDelta;
    }
}
package cc.fascinated.fascinatedutils.common.culling.visibility;

/**
 * Counts the subjects of one kind that vanilla extracts for drawing. The render thread counts each extraction as it happens
 * and publishes the finished frame's total when the next frame starts, so readers on other threads always see a complete
 * number rather than a count that is still running.
 */
public class ExtractionCounter {
    private int runningCount = 0;
    private volatile int drawnCount = 0;

    /**
     * Counts one subject vanilla extracted for drawing in the frame being extracted. Called on the render thread.
     */
    public void markExtracted() {
        runningCount++;
    }

    /**
     * Publishes the running count as the drawn count of the finished frame and starts a new frame. Called on the render thread
     * before vanilla extracts any subject of this kind.
     */
    public void advance() {
        drawnCount = runningCount;
        runningCount = 0;
    }

    /**
     * Returns how many subjects were drawn in the most recently finished frame.
     *
     * @return the drawn count of the last published frame
     */
    public int getDrawnCount() {
        return drawnCount;
    }
}

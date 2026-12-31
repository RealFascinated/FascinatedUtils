package cc.fascinated.fascinatedutils.platform.client.thread;

/**
 * Schedules work on the client thread.
 */
public interface MainThread {
    /**
     * Submits a task to the client thread.
     *
     * @param task the work to execute
     */
    void execute(Runnable task);
}

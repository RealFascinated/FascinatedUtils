package cc.fascinated.fascinatedutils.common.culling.thread;

/**
 * A daemon cull pass that {@link CullThreadLifecycle} starts on its own thread and stops when the setting turns off or
 * the client leaves the world.
 */
public interface CullWorker extends Runnable {
    /**
     * Asks the pass to exit after its current iteration. Safe to call from any thread.
     */
    void stop();
}

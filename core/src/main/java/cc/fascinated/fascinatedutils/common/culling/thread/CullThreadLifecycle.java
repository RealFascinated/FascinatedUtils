package cc.fascinated.fascinatedutils.common.culling.thread;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * Mirrors a turbo setting and starts or stops its daemon cull thread when the setting changes or the client
 * enters or leaves a world.
 *
 * @param <T> the cull pass type run on the thread
 */
public class CullThreadLifecycle<T extends CullWorker> {
    private final BooleanSupplier settingEnabled;
    private final BooleanSupplier inWorld;
    private final Supplier<T> taskFactory;
    private final String threadName;
    private final Runnable onThreadStarted;
    private Thread thread;
    private boolean previousEnabledState = false;

    /**
     * Snapshot of the setting for hot paths on the render thread; refreshed each client tick.
     */
    private volatile boolean enabled = false;

    private volatile T task;

    /**
     * Creates a lifecycle that starts no thread until {@link #onClientStarted()} or {@link #onClientTick()} runs.
     *
     * @param settingEnabled supplies whether the user has the turbo setting on and it is supported
     * @param inWorld supplies whether a world is loaded
     * @param taskFactory creates a fresh cull pass each time a thread starts
     * @param threadName the name given to the daemon thread
     * @param onThreadStarted runs on the client thread just before a new thread starts, to reset per-session state
     */
    public CullThreadLifecycle(BooleanSupplier settingEnabled, BooleanSupplier inWorld, Supplier<T> taskFactory,
                               String threadName, Runnable onThreadStarted) {
        this.settingEnabled = settingEnabled;
        this.inWorld = inWorld;
        this.taskFactory = taskFactory;
        this.threadName = threadName;
        this.onThreadStarted = onThreadStarted;
    }

    /**
     * Whether the turbo system is on and has a running cull task, so culled flags can be trusted.
     *
     * @return true when mixins should apply culling
     */
    public boolean isEnabled() {
        return enabled && task != null;
    }

    /**
     * The cull pass currently running, or null while culling is off.
     *
     * @return the active cull pass, or null
     */
    public T getTask() {
        return task;
    }

    /**
     * Whether the cull thread is still running.
     *
     * @return true while the thread that runs the current cull pass is alive
     */
    public boolean isThreadAlive() {
        return task != null && thread != null && thread.isAlive();
    }

    private boolean shouldRun() {
        return settingEnabled.getAsBoolean() && inWorld.getAsBoolean();
    }

    /**
     * Starts the thread if the setting is on when the client finishes starting.
     */
    public void onClientStarted() {
        previousEnabledState = shouldRun();
        enabled = previousEnabledState;
        if (previousEnabledState && !startThread()) {
            previousEnabledState = false;
        }
    }

    /**
     * Starts or stops the thread when the setting or the world changes, and restarts a worker that died.
     */
    public void onClientTick() {
        boolean nowEnabled = shouldRun();
        enabled = nowEnabled;
        if (nowEnabled == previousEnabledState) {
            if (nowEnabled && task != null && thread != null && !thread.isAlive()) {
                // The worker died; start a fresh one so nothing stays hidden forever.
                task = null;
                if (!startThread()) {
                    previousEnabledState = false;
                }
            }
            return;
        }

        previousEnabledState = nowEnabled;
        if (nowEnabled) {
            if (!startThread()) {
                // The previous worker has not exited yet; retry on the next tick.
                previousEnabledState = false;
            }
        }
        else {
            stopThread();
        }
    }

    /**
     * Turns culling off and stops the thread when the client shuts down.
     */
    public void onClientStopping() {
        enabled = false;
        stopThread();
    }

    private boolean startThread() {
        if (thread != null && thread.isAlive()) {
            if (task != null) {
                return true;
            }
            // A stopped worker may still be finishing its pass; never run two cull threads at once. Retry next tick
            // instead of blocking the client thread.
            return false;
        }
        task = taskFactory.get();
        onThreadStarted.run();
        thread = new Thread(task, threadName);
        thread.setDaemon(true);
        thread.start();
        return true;
    }

    private void stopThread() {
        if (task != null) {
            task.stop();
        }
        task = null;
    }
}

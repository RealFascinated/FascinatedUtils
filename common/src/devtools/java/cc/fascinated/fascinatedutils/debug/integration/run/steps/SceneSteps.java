package cc.fascinated.fascinatedutils.debug.integration.run.steps;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.BooleanSupplier;

/**
 * Sequences actions on the client thread. Each completed step yields to Minecraft before the next one runs.
 */
public class SceneSteps {
    private static final int TIMEOUT_TICKS = 200;
    private final Deque<Step> pending = new ArrayDeque<>();
    private int waitingTicks;

    private record Step(String description, BooleanSupplier complete) {
    }

    /**
     * Queues a single action. An action is never retried.
     *
     * @param action the client interaction to perform
     */
    public void run(Runnable action) {
        await("client action", () -> {
            action.run();
            return true;
        });
    }

    /**
     * Polls a condition once a tick without blocking rendering or the integrated server.
     *
     * @param description what the test is waiting for, included on timeout
     * @param condition the observable result of a previous action
     */
    public void await(String description, BooleanSupplier condition) {
        pending.addLast(new Step(description, condition));
    }

    /**
     * Advances the current step.
     *
     * @return whether the queue has drained
     */
    public boolean advance() {
        Step step = pending.peekFirst();
        if (step == null) {
            return true;
        }
        if (step.complete().getAsBoolean()) {
            pending.removeFirst();
            waitingTicks = 0;
        } else if (++waitingTicks >= TIMEOUT_TICKS) {
            throw new AssertionError("Timed out waiting for " + step.description());
        }
        return pending.isEmpty();
    }
}

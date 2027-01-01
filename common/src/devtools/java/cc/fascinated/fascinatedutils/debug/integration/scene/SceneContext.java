package cc.fascinated.fascinatedutils.debug.integration.scene;

import cc.fascinated.fascinatedutils.debug.integration.helpers.gui.ClientInput;
import cc.fascinated.fascinatedutils.debug.integration.helpers.gui.ScreenDriver;
import cc.fascinated.fascinatedutils.debug.integration.run.steps.SceneSteps;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import net.minecraft.client.Minecraft;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;

@RequiredArgsConstructor
public class SceneContext {
    private static final int COMMANDS_PER_TICK = 4;

    @Getter
    private final Minecraft minecraft;
    @Getter
    private final SceneSteps steps = new SceneSteps();
    @Getter
    private final ClientInput input = new ClientInput();
    @Getter
    private final ScreenDriver screens = new ScreenDriver(steps, input);
    private final Deque<String> pendingCommands = new ArrayDeque<>();
    private final Deque<Runnable> cleanup = new ArrayDeque<>();

    /**
     * Queues a server command (without the leading slash).
     *
     * @param command the command to run as the player
     */
    public void command(String command) {
        pendingCommands.add(command);
    }

    /**
     * Queues a command that runs at the world surface of a column relative to the world origin.
     *
     * @param offsetX the column x
     * @param offsetZ the column z
     * @param command the command to run there, using {@code ~} coordinates
     */
    public void surfaceCommand(int offsetX, int offsetZ, String command) {
        command(String.format(Locale.ROOT, "execute positioned %d 0 %d positioned over world_surface run %s", offsetX, offsetZ, command));
    }

    /**
     * Sends up to a few queued commands. Called by the runner each tick.
     */
    public void flushCommands() {
        for (int sent = 0; sent < COMMANDS_PER_TICK && !pendingCommands.isEmpty(); sent++) {
            minecraft.getConnection().sendCommand(pendingCommands.poll());
        }
    }

    /**
     * Reports whether queued commands are still waiting to be sent.
     *
     * @return true while commands are queued
     */
    public boolean hasPendingCommands() {
        return !pendingCommands.isEmpty();
    }

    /**
     * Registers a restoration immediately before changing client state. Restorations run in reverse order
     * on both success and failure.
     *
     * @param restore the action that restores the previous state
     */
    public void onCleanup(Runnable restore) {
        cleanup.push(restore);
    }

    public void releaseAll() {
        input.releaseAll();
        screens.close();
        while (!cleanup.isEmpty()) {
            cleanup.pop().run();
        }
    }
}

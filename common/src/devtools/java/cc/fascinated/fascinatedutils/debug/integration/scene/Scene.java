package cc.fascinated.fascinatedutils.debug.integration.scene;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PROTECTED)
public abstract class Scene {
    private final String id;
    private final String description;

    public boolean requiresTitleMenu() {
        return false;
    }

    /**
     * Prepares the scene after the camera is in place. Queue commands, hold keys or open screens through the context.
     *
     * @param context the running scene's helpers
     */
    public void setup(SceneContext context) {
    }

    /**
     * Called every client tick while the scene settles.
     *
     * @param context the running scene's helpers
     * @param tick    ticks since setup finished, counting from 0
     */
    public void onTick(SceneContext context, int tick) {
    }

    /**
     * Undoes the scene before the next one starts. Keys held and screens opened through the context are released
     * automatically after this.
     *
     * @param context the running scene's helpers
     */
    public void teardown(SceneContext context) {
    }

    /**
     * Checks the resulting client state before teardown.
     *
     * @param context the active scene context
     */
    public void verify(SceneContext context) {
    }
}

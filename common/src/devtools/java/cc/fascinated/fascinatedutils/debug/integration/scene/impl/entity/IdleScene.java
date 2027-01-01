package cc.fascinated.fascinatedutils.debug.integration.scene.impl.entity;

import cc.fascinated.fascinatedutils.client.runtime.AlumiteRuntime;
import cc.fascinated.fascinatedutils.debug.integration.scene.Scene;
import cc.fascinated.fascinatedutils.debug.integration.scene.SceneContext;

/**
 * The fixed camera over terrain with every module enabled and the HUD drawn.
 */
public class IdleScene extends Scene {
    public static final String ID = "idle";

    public IdleScene() {
        super(ID, "Fixed camera over terrain, every module enabled, HUD drawn");
    }

    @Override
    public void verify(SceneContext context) {
        if (AlumiteRuntime.INSTANCE.getHudManager().visibleWidgets().isEmpty()) {
            throw new AssertionError("No HUD widgets visible in the loaded world");
        }
    }
}

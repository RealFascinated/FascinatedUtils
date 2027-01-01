package cc.fascinated.fascinatedutils.debug.integration.scene.impl.environment;

import cc.fascinated.fascinatedutils.debug.integration.scene.Scene;
import cc.fascinated.fascinatedutils.debug.integration.scene.SceneContext;

/**
 * The camera inside a block of water, so the water fog path runs instead of the atmospheric one.
 */
public class WaterScene extends Scene {
    public static final String ID = "water";
    private static final String WATER_VOLUME = "~-3 ~-3 ~-3 ~3 ~3 ~3";

    public WaterScene() {
        super(ID, "Camera submerged in a 7x7x7 block of water");
    }

    @Override
    public void setup(SceneContext context) {
        context.command("fill " + WATER_VOLUME + " water");
    }

    @Override
    public void verify(SceneContext context) {
        if (!context.getMinecraft().player.isUnderWater()) {
            throw new AssertionError("Player did not enter water");
        }
    }

    @Override
    public void teardown(SceneContext context) {
        context.command("fill " + WATER_VOLUME + " air replace water");
    }
}

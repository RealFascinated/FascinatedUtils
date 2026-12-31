package cc.fascinated.fascinatedutils.renderer.world;

import lombok.experimental.UtilityClass;
import net.fabricmc.loader.api.FabricLoader;
import net.irisshaders.iris.api.v0.IrisApi;
import net.irisshaders.iris.api.v0.IrisProgram;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;

/**
 * Render types for the mod's world-space geometry (waypoint beams and block fills).
 *
 * <p>1.21.11 only creates custom render types inside the engine, so the mod draws with the vanilla debug filled box
 * type, which is the translucent position-colour type the mod's geometry needs.
 */
@UtilityClass
public class FascinatedWorldRenderTypes {
    /**
     * Translucent position-colour type used for world-space beams and block fills.
     */
    public static final RenderType WORLD_BEAM = RenderTypes.debugFilledBox();

    /**
     * Assigns the vanilla debug filled box pipeline to Iris's basic program, so shader packs do not fail with a missing
     * {@code minecraft:pipeline/debug_filled_box} program. No-op if Iris is not loaded.
     */
    public static void registerWithIris() {
        if (!FabricLoader.getInstance().isModLoaded("iris")) {
            return;
        }
        IrisApi.getInstance().assignPipeline(WORLD_BEAM.pipeline(), IrisProgram.BASIC);
    }
}

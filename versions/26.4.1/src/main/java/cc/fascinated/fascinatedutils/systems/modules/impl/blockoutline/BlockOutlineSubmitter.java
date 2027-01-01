package cc.fascinated.fascinatedutils.systems.modules.impl.blockoutline;

import cc.fascinated.fascinatedutils.renderer.world.FascinatedWorldRenderTypes;
import cc.fascinated.fascinatedutils.renderer.world.WorldBoxFaces;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.renderer.state.level.BlockOutlineRenderState;
import lombok.experimental.UtilityClass;
import org.jspecify.annotations.Nullable;

/**
 * Submits the block color fill for the targeted block, drawn from the Minecraft block outline hook.
 * The box math lives in {@link BlockOutlineBoxes}; this class only binds it to the game's render context.
 */
@UtilityClass
public class BlockOutlineSubmitter {

    /**
     * Fills the outline shape with the block color as the vanilla outline is about to be submitted.
     *
     * @param context      the render context of the current level pass
     * @param outlineState the outline being submitted, or {@code null} when no block is targeted
     * @return {@code true} so the vanilla outline still submits
     */
    public static boolean onBeforeBlockOutline(LevelSubmitContext context, @Nullable BlockOutlineRenderState outlineState) {
        if (outlineState != null && BlockOutlineBoxes.isFillEnabled()) {
            BlockOutlineBoxes.submitBlockBox(outlineState.pos(), outlineState.shape().bounds(), context.levelState().cameraRenderState.pos, (minX, minY, minZ, maxX, maxY, maxZ, argb, includeCaps) -> context.submitNodeCollector().submitCustomGeometry(context.poseStack(), FascinatedWorldRenderTypes.WORLD_BEAM, (pose, consumer) -> WorldBoxFaces.emitBoxFaces(consumer, pose, minX, minY, minZ, maxX, maxY, maxZ, argb, includeCaps)));
        }
        return true;
    }
}

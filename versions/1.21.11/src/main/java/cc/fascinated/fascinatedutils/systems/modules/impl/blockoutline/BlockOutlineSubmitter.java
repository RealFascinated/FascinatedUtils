package cc.fascinated.fascinatedutils.systems.modules.impl.blockoutline;

import cc.fascinated.fascinatedutils.debug.perf.core.PerfProbe;
import cc.fascinated.fascinatedutils.renderer.world.FascinatedWorldRenderTypes;
import cc.fascinated.fascinatedutils.renderer.world.WorldBoxFaces;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import lombok.experimental.UtilityClass;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.renderer.state.BlockOutlineRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

/**
 * Submits the block color fill for the targeted block, drawn from the Minecraft block outline hook.
 * Lives outside the module so the module stays free of Minecraft render types.
 */
@UtilityClass
public class BlockOutlineSubmitter {
    private static final PerfProbe.Section RENDER_SECTION = PerfProbe.INSTANCE.section("blockoutline.render");

    /**
     * Fills the outline shape with the block color as the vanilla outline is about to be submitted.
     *
     * @param context      the render context of the current level pass
     * @param outlineState the outline being submitted, or {@code null} when no block is targeted
     * @return {@code true} so the vanilla outline still submits
     */
    public static boolean onBeforeBlockOutline(WorldRenderContext context, @Nullable BlockOutlineRenderState outlineState) {
        if (outlineState != null) {
            submitBlockBox(context, outlineState);
        }
        return true;
    }

    /**
     * Submits the block color box for the targeted block when the module and its block color are enabled.
     *
     * @param context      the render context of the current level pass
     * @param outlineState the outline being submitted
     */
    private static void submitBlockBox(WorldRenderContext context, BlockOutlineRenderState outlineState) {
        long start = RENDER_SECTION.begin();
        try {
            Optional<BlockOutlineModule> moduleOptional = ModuleRegistry.INSTANCE.getModule(BlockOutlineModule.class);
            if (moduleOptional.isEmpty() || !moduleOptional.get().isEnabled() || !moduleOptional.get().getShowBlockColor().isEnabled()) {
                return;
            }

            BlockOutlineModule module = moduleOptional.get();
            Vec3 cameraPos = context.gameRenderer().getMainCamera().position();
            BlockPos blockPos = outlineState.pos();
            AABB bounds = outlineState.shape().bounds();

            float minX = (float) (bounds.minX + blockPos.getX() - cameraPos.x);
            float minY = (float) (bounds.minY + blockPos.getY() - cameraPos.y);
            float minZ = (float) (bounds.minZ + blockPos.getZ() - cameraPos.z);
            float maxX = (float) (bounds.maxX + blockPos.getX() - cameraPos.x);
            float maxY = (float) (bounds.maxY + blockPos.getY() - cameraPos.y);
            float maxZ = (float) (bounds.maxZ + blockPos.getZ() - cameraPos.z);

            int argb = module.getBlockColor().getResolvedArgb();

            VertexConsumer consumer = context.consumers().getBuffer(FascinatedWorldRenderTypes.WORLD_BEAM);
            WorldBoxFaces.emitBoxFaces(consumer, context.matrices().last(), minX, minY, minZ, maxX, maxY, maxZ, argb, true);
        } finally {
            RENDER_SECTION.end(start);
        }
    }
}

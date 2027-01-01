package cc.fascinated.fascinatedutils.systems.turboentities.extract;

import cc.fascinated.fascinatedutils.client.runtime.AlumiteRuntime;
import cc.fascinated.fascinatedutils.common.culling.visibility.Cullable;
import cc.fascinated.fascinatedutils.common.culling.visibility.ShadowPass;
import cc.fascinated.fascinatedutils.platform.client.ClientAccess;
import cc.fascinated.fascinatedutils.systems.turboentities.EntitiesCullTask;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Turbo entities' block entity extraction gate. The dispatch mixin only hooks the vanilla extraction and delegates here.
 */
public class BlockEntityExtractHooks {
    private final ShadowPass shadowPass = new ShadowPass();

    /**
     * Returns whether a culled block entity is skipped during extraction. A block entity whose renderer draws off screen
     * is never skipped, because the renderer still needs its state.
     *
     * @param blockEntity the block entity vanilla is about to extract
     * @param dispatcher the dispatcher that owns the renderer lookup
     * @return true when the block entity should not be extracted this frame
     */
    public boolean skipsExtraction(BlockEntity blockEntity, BlockEntityRenderDispatcher dispatcher) {
        if (!(blockEntity instanceof Cullable cullable) || !cullable.alumite$isCulled()) {
            return false;
        }
        if (!AlumiteRuntime.INSTANCE.getTurboEntities().isEnabled() || shadowPass.isActive()) {
            return false;
        }

        EntitiesCullTask cullTask = AlumiteRuntime.INSTANCE.getTurboEntities().getCullTask();
        Vec3 cameraPos = ClientAccess.mainCamera().position();
        if (cullTask == null || !cullTask.trustsFlagsFrom(cameraPos.x, cameraPos.y, cameraPos.z) || !cullTask.isInBlockEntityRange(blockEntity, cameraPos)) {
            return false;
        }

        BlockEntityRenderer<?, ?> blockEntityRenderer = dispatcher.getRenderer(blockEntity);
        return blockEntityRenderer != null && !blockEntityRenderer.shouldRenderOffScreen();
    }
}

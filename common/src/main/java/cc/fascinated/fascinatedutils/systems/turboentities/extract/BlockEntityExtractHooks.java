package cc.fascinated.fascinatedutils.systems.turboentities.extract;

import cc.fascinated.fascinatedutils.client.runtime.AlumiteRuntime;
import cc.fascinated.fascinatedutils.common.culling.visibility.Cullable;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Turbo entities' block entity extraction gate. The dispatch mixin only hooks the vanilla extraction and delegates here.
 */
public class BlockEntityExtractHooks {

    /**
     * Returns whether a culled block entity is skipped during extraction. A block entity whose renderer draws off screen
     * is never skipped, because the renderer still needs its state.
     *
     * @param blockEntity the block entity vanilla is about to extract
     * @param dispatcher the dispatcher that owns the renderer lookup
     * @return true when the block entity should not be extracted this frame
     */
    public boolean skipsExtraction(BlockEntity blockEntity, BlockEntityRenderDispatcher dispatcher) {
        if (!AlumiteRuntime.INSTANCE.getTurboEntities().isEnabled()) {
            return false;
        }
        if (!(blockEntity instanceof Cullable cullable) || !cullable.alumite$isCulled()) {
            return false;
        }

        BlockEntityRenderer<?, ?> blockEntityRenderer = dispatcher.getRenderer(blockEntity);
        return blockEntityRenderer != null && !blockEntityRenderer.shouldRenderOffScreen();
    }
}

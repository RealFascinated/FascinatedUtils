package cc.fascinated.fascinatedutils.mixin.levelextractor.turboentities;

import cc.fascinated.fascinatedutils.systems.turboentities.extract.BlockEntityExtractHooks;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockEntityRenderDispatcher.class)
public abstract class BlockEntityRenderDispatcherMixin {
    @Unique
    private static final BlockEntityExtractHooks ALUMITE$HOOKS = new BlockEntityExtractHooks();

    @Inject(method = "tryExtractRenderState", at = @At("HEAD"), cancellable = true)
    private void alumite$tryExtractRenderState(BlockEntity blockEntity, float partialTicks, CrumblingOverlay breakProgress, boolean isGloballyRendered, CallbackInfoReturnable<BlockEntityRenderState> info) {
        if (ALUMITE$HOOKS.skipsExtraction(blockEntity, (BlockEntityRenderDispatcher) (Object) this)) {
            info.setReturnValue(null);
        }
    }

    @Inject(method = "tryExtractRenderState", at = @At("RETURN"))
    private void alumite$recordBlockEntityExtracted(CallbackInfoReturnable<BlockEntityRenderState> info) {
        ALUMITE$HOOKS.recordBlockEntityExtracted(info.getReturnValue());
    }
}

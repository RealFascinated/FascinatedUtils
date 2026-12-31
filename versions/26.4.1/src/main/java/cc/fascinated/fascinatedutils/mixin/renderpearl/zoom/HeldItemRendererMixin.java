package cc.fascinated.fascinatedutils.mixin.renderpearl.zoom;

import cc.fascinated.fascinatedutils.systems.zoom.HeldItemZoomHooks;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FirstPersonHandsAndItemsRenderer.class)
public class HeldItemRendererMixin {
    @Unique
    private static final HeldItemZoomHooks ALUMITE$HELD_ITEM_ZOOM = new HeldItemZoomHooks();

    @Inject(method = "submitHandsWithItems", at = @At("HEAD"), cancellable = true)
    private void alumite$hideHandWhileZoomed(float frameInterp, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, PlayerRenderState playerState, FirstPersonHandsAndItemsRenderState state, CallbackInfo callbackInfo) {
        if (ALUMITE$HELD_ITEM_ZOOM.hidesHeldItem()) {
            callbackInfo.cancel();
        }
    }
}

package cc.fascinated.fascinatedutils.mixin.renderpearl.zoom;

import cc.fascinated.fascinatedutils.systems.zoom.HeldItemZoomHooks;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hides the first-person hands and held item on 26.2 while the zoom event is cancelled.
 */
@Mixin(ItemInHandRenderer.class)
public class HeldItemRendererMixin {
    @Unique
    private static final HeldItemZoomHooks ALUMITE$HELD_ITEM_ZOOM = new HeldItemZoomHooks();

    /**
     * Cancels the hand submission when a {@link FirstPersonHeldItemRenderEvent} is cancelled by a listener.
     *
     * @param frameInterp the partial tick of the frame
     * @param poseStack the pose stack the hands are drawn with
     * @param submitNodeCollector the collector the hands are submitted to
     * @param player the local player
     * @param lightCoords the packed light coordinates
     * @param callbackInfo mixin callback
     */
    @Inject(method = "renderHandsWithItems", at = @At("HEAD"), cancellable = true)
    private void alumite$hideHandWhileZoomed(float frameInterp, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, LocalPlayer player, int lightCoords, CallbackInfo callbackInfo) {
        if (ALUMITE$HELD_ITEM_ZOOM.hidesHeldItem()) {
            callbackInfo.cancel();
        }
    }
}

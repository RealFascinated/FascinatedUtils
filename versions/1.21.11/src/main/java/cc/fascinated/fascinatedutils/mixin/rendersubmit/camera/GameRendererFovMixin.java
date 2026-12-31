package cc.fascinated.fascinatedutils.mixin.rendersubmit.camera;

import cc.fascinated.fascinatedutils.platform.client.camera.ClientFovPost;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lets modules replace the vertical field of view after vanilla has computed it. On 1.21.11 the computation lives in
 * {@link GameRenderer#getFov}, not on the camera.
 */
@Mixin(GameRenderer.class)
public class GameRendererFovMixin {
    @Unique
    private static final ClientFovPost ALUMITE$CLIENT_FOV = new ClientFovPost();

    /**
     * Posts the client FOV event with the vanilla FOV and uses the event's FOV as the result.
     *
     * @param camera the camera the FOV is computed for, unused
     * @param partialTick the partial tick of the frame
     * @param useFovSetting whether the FOV option is applied
     * @param callbackInfo the callback info carrying the vanilla FOV and receiving the event's FOV
     */
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void alumite$postClientFov(Camera camera, float partialTick, boolean useFovSetting, CallbackInfoReturnable<Float> callbackInfo) {
        callbackInfo.setReturnValue(ALUMITE$CLIENT_FOV.applyClientFov(partialTick, useFovSetting, callbackInfo.getReturnValue()));
    }
}

package cc.fascinated.fascinatedutils.mixin.devtools.integration;

import cc.fascinated.fascinatedutils.debug.integration.run.automation.IntegrationScreenshots;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Moves the pointer off screen while the integration harness captures screenshots, so the cursor stays out of the images.
 */
@Mixin(MouseHandler.class)
public abstract class MouseHandlerScreenshotMixin {

    @Inject(method = {
        "getScaledXPos(Lcom/mojang/blaze3d/platform/Window;)D",
        "getScaledYPos(Lcom/mojang/blaze3d/platform/Window;)D"
    }, at = @At("HEAD"), cancellable = true)
    private void alumite$useOffScreenShotPointer(Window window, CallbackInfoReturnable<Double> callbackInfo) {
        if (IntegrationScreenshots.INSTANCE.isEnabled()) {
            callbackInfo.setReturnValue(-1.0);
        }
    }
}

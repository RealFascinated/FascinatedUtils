package cc.fascinated.fascinatedutils.mixin.common.macosresolution;

import cc.fascinated.fascinatedutils.client.runtime.AlumiteRuntime;
import com.mojang.blaze3d.platform.MacosUtil;
import com.mojang.blaze3d.platform.Window;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Window.class)
public class WindowMixin {
    @Shadow
    private int framebufferWidth;

    @Shadow
    private int framebufferHeight;

    @Inject(method = "refreshFramebufferSize", at = @At(value = "RETURN"))
    private void alumite$afterUpdateFrameBufferSize(CallbackInfo ci) {
        // prevents mis-scaled startup screen
        if (MacosUtil.IS_MACOS && AlumiteRuntime.INSTANCE.getSettings().getReduceMacOSResolution().isEnabled()) {
            framebufferWidth /= 2;
            framebufferHeight /= 2;
        }
    }
}

package cc.fascinated.fascinatedutils.mixin.common.framerate;

import cc.fascinated.fascinatedutils.systems.framerate.UnfocusedFramerateHooks;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.blaze3d.platform.FramerateLimitTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FramerateLimitTracker.class)
public class FramerateLimitTrackerMixin {
    @Unique
    private final UnfocusedFramerateHooks alumite$unfocusedFramerateHooks = new UnfocusedFramerateHooks();

    /**
     * Lowers the framerate limit while the game window is not focused.
     *
     * @param vanillaLimit the limit vanilla chose for this frame
     * @return the limit the frame uses
     */
    @ModifyReturnValue(method = "getFramerateLimit", at = @At("RETURN"))
    private int alumite$capUnfocusedFramerate(int vanillaLimit) {
        return alumite$unfocusedFramerateHooks.capFramerateLimit(vanillaLimit);
    }
}

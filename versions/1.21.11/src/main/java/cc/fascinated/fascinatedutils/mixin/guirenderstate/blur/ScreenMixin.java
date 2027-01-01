package cc.fascinated.fascinatedutils.mixin.guirenderstate.blur;

import cc.fascinated.fascinatedutils.systems.blur.ScreenBlurHooks;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class ScreenMixin {
    @Unique
    private static final ScreenBlurHooks ALUMITE$BLUR = new ScreenBlurHooks();

    @Inject(method = "renderBlurredBackground", at = @At("HEAD"))
    private void alumite$onBlurBackground(GuiGraphics graphics, CallbackInfo ci) {
        ALUMITE$BLUR.onBlurredBackground((Screen) (Object) this);
    }

    @Inject(method = "renderTransparentBackground", at = @At("HEAD"))
    private void alumite$onTransparentBackground(GuiGraphics graphics, CallbackInfo ci) {
        if (ALUMITE$BLUR.onTransparentBackground((Screen) (Object) this)) {
            graphics.blurBeforeThisStratum();
        }
    }
}

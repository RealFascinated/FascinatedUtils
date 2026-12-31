package cc.fascinated.fascinatedutils.mixin.vibrancy;

import cc.fascinated.fascinatedutils.systems.modules.impl.vibrancy.VibrancyModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.vibrancy.VibrancyPostEffectRequest;
import cc.fascinated.fascinatedutils.platform.gui.asset.MinecraftAsset;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Requests the vibrancy post effect each frame on renderers that keep a set of requested post effects.
 */
@Mixin(GameRenderer.class)
public abstract class VibrancyGameRendererMixin {
    @Unique
    private static final VibrancyPostEffectRequest ALUMITE$VIBRANCY_REQUEST = new VibrancyPostEffectRequest(new MinecraftAsset(VibrancyModule.POST_EFFECT_ID).identifier());

    @Inject(method = "update", at = @At("RETURN"))
    private void alumite$requestVibrancy(CallbackInfo callbackInfo) {
        ALUMITE$VIBRANCY_REQUEST.request(((GameRenderer) (Object) this).getRequestedPostEffects());
    }
}

package cc.fascinated.fascinatedutils.mixin.vibrancy;

import cc.fascinated.fascinatedutils.platform.gui.asset.MinecraftAsset;
import cc.fascinated.fascinatedutils.systems.modules.Module;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.vibrancy.VibrancyModule;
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
    private static final MinecraftAsset ALUMITE$VIBRANCY_EFFECT = new MinecraftAsset(VibrancyModule.POST_EFFECT_ID);

    @Inject(method = "update", at = @At("RETURN"))
    private void alumite$requestVibrancy(CallbackInfo callbackInfo) {
        if (ModuleRegistry.INSTANCE.getModule(VibrancyModule.class).filter(Module::isEnabled).isPresent()) {
            ((GameRenderer) (Object) this).getRequestedPostEffects().add(ALUMITE$VIBRANCY_EFFECT.identifier());
        }
    }
}

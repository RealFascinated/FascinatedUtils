package cc.fascinated.fascinatedutils.mixin.vibrancy;

import cc.fascinated.fascinatedutils.platform.gui.asset.MinecraftAsset;
import cc.fascinated.fascinatedutils.systems.modules.Module;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.vibrancy.VibrancyModule;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Holds the renderer's single post-effect slot for vibrancy on 1.21.11, where only one post effect is active at a time.
 * Each client tick the slot is taken while the module is enabled, re-enabled after vanilla's F4 toggle switches it
 * off, and cleared only while it still holds vibrancy.
 */
@Mixin(GameRenderer.class)
public abstract class VibrancyGameRendererMixin {
    @Unique
    private static final MinecraftAsset ALUMITE$VIBRANCY_EFFECT = new MinecraftAsset(VibrancyModule.POST_EFFECT_ID);

    @Shadow
    private boolean effectActive;

    // Private setter on the renderer; Mixin ignores this body and only binds the call to the vanilla method.
    @Shadow
    private void setPostEffect(Identifier postEffectId) {
    }

    @Inject(method = "tick", at = @At("RETURN"))
    private void alumite$holdVibrancySlot(CallbackInfo callbackInfo) {
        GameRenderer gameRenderer = (GameRenderer) (Object) this;
        Identifier vibrancyId = ALUMITE$VIBRANCY_EFFECT.identifier();
        boolean slotIsVibrancy = vibrancyId.equals(gameRenderer.currentPostEffect());
        boolean vibrancyEnabled = ModuleRegistry.INSTANCE.getModule(VibrancyModule.class).filter(Module::isEnabled).isPresent();
        if (!vibrancyEnabled) {
            if (slotIsVibrancy) {
                gameRenderer.clearPostEffect();
            }
            return;
        }
        if (slotIsVibrancy) {
            // Vanilla F4 toggles effectActive, which would switch vibrancy off.
            this.effectActive = true;
            return;
        }
        this.setPostEffect(vibrancyId);
    }
}

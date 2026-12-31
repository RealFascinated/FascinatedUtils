package cc.fascinated.fascinatedutils.mixin.vibrancy;

import cc.fascinated.fascinatedutils.platform.gui.asset.MinecraftAsset;
import cc.fascinated.fascinatedutils.systems.modules.impl.vibrancy.VibrancyModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.vibrancy.VibrancyPostEffectSlot;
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
 * The slot decision is shared with the other versions that use the same slot; this hook only applies it to the renderer.
 */
@Mixin(GameRenderer.class)
public abstract class VibrancyGameRendererMixin {
    @Unique
    private static final VibrancyPostEffectSlot ALUMITE$VIBRANCY_SLOT = new VibrancyPostEffectSlot(new MinecraftAsset(VibrancyModule.POST_EFFECT_ID).identifier());

    @Shadow
    private boolean effectActive;

    // Private setter on the renderer; Mixin ignores this body and only binds the call to the vanilla method.
    @Shadow
    private void setPostEffect(Identifier postEffectId) {
    }

    @Inject(method = "tick", at = @At("RETURN"))
    private void alumite$holdVibrancySlot(CallbackInfo callbackInfo) {
        GameRenderer gameRenderer = (GameRenderer) (Object) this;
        VibrancyPostEffectSlot.Action action = ALUMITE$VIBRANCY_SLOT.nextAction(gameRenderer.currentPostEffect());
        if (action == VibrancyPostEffectSlot.Action.CLEAR) {
            gameRenderer.clearPostEffect();
        } else if (action == VibrancyPostEffectSlot.Action.KEEP_ACTIVE) {
            // Vanilla F4 toggles effectActive, which would switch vibrancy off.
            this.effectActive = true;
        } else if (action == VibrancyPostEffectSlot.Action.TAKE) {
            this.setPostEffect(ALUMITE$VIBRANCY_SLOT.identifier());
        }
    }
}

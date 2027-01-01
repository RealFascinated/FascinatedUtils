package cc.fascinated.fascinatedutils.mixin.vibrancy;

import cc.fascinated.fascinatedutils.platform.gui.asset.MinecraftAsset;
import cc.fascinated.fascinatedutils.systems.modules.Module;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.vibrancy.VibrancyModule;
import com.mojang.blaze3d.resource.CrossFrameResourcePool;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelTargetBundle;
import net.minecraft.client.renderer.PostChain;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Runs the vibrancy post chain over the world on 1.21.11. The renderer keeps a single post-effect slot, so vibrancy
 * must not take it: that would replace the spectator post effects vanilla sets there.
 */
@Mixin(GameRenderer.class)
public abstract class VibrancyGameRendererMixin {
    @Unique
    private static final MinecraftAsset ALUMITE$VIBRANCY_EFFECT = new MinecraftAsset(VibrancyModule.POST_EFFECT_ID);

    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    @Final
    private CrossFrameResourcePool resourcePool;

    /**
     * Applies vibrancy after the entity outline pass, so the world's own post effect (blur, spectator shaders) is drawn on top of it.
     *
     * @param callbackInfo the mixin callback info
     */
    @Inject(
        method = "render",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;doEntityOutline()V", shift = At.Shift.AFTER)
    )
    private void alumite$applyVibrancy(CallbackInfo callbackInfo) {
        if (ModuleRegistry.INSTANCE.getModule(VibrancyModule.class).filter(Module::isEnabled).isEmpty()) {
            return;
        }

        PostChain vibrancyChain = this.minecraft.getShaderManager()
            .getPostChain(ALUMITE$VIBRANCY_EFFECT.identifier(), LevelTargetBundle.MAIN_TARGETS);
        if (vibrancyChain != null) {
            vibrancyChain.process(((GameRenderer) (Object) this).mainRenderTarget(), this.resourcePool);
        }
    }
}

package cc.fascinated.fascinatedutils.mixin.rendersubmit.fullbright;

import cc.fascinated.fascinatedutils.systems.modules.impl.fullbright.FullbrightLighting;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.state.LightmapRenderState;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Forces the lightmap render state to full brightness while the fullbright module is enabled.
 */
@Mixin(LightmapRenderStateExtractor.class)
public class LightmapRenderStateExtractorMixin {
    @Unique
    private static final FullbrightLighting ALUMITE$FULLBRIGHT = new FullbrightLighting();

    @Shadow
    private boolean needsUpdate;

    @Unique
    private boolean previousFullbright = false;

    @Inject(method = "extract", at = @At("HEAD"))
    private void alumite$onExtractHead(LightmapRenderState renderState, float partialTicks, CallbackInfo ci) {
        if (!ALUMITE$FULLBRIGHT.isEnabled() && previousFullbright) {
            // Force vanilla logic to run this frame by pretending update is needed
            this.needsUpdate = true;
        }
    }

    @Inject(method = "extract", at = @At("RETURN"))
    private void alumite$onExtractReturn(LightmapRenderState renderState, float partialTicks, CallbackInfo ci) {
        boolean enabled = ALUMITE$FULLBRIGHT.isEnabled();

        if (enabled) {
            float brightness = ALUMITE$FULLBRIGHT.brightness();
            renderState.ambientColor = new Vector3f(brightness, brightness, brightness);
            renderState.darknessEffectScale = 0.0F;
            renderState.needsUpdate = true;
        }

        previousFullbright = enabled;
    }
}

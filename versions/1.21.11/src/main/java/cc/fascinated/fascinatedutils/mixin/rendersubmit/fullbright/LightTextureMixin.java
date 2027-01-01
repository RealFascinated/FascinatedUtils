package cc.fascinated.fascinatedutils.mixin.rendersubmit.fullbright;

import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.fullbright.FullbrightModule;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.LightTexture;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Forces the lightmap to full brightness while the fullbright module is enabled.
 * On 1.21.11 the lightmap uniform is written inside {@link LightTexture#updateLightTexture(float)}, so the ambient
 * colour and darkness scale are overridden at the point they are written instead of on a render state.
 */
@Mixin(LightTexture.class)
public class LightTextureMixin {

    @Shadow
    private boolean updateLightTexture;

    @Unique
    private boolean previousFullbright = false;

    /**
     * Re-runs the lightmap update while fullbright is on, and once after it turns off so vanilla lighting comes back.
     *
     * @param partialTicks the partial tick of the frame, unused
     * @param callbackInfo the callback info of the injection, unused
     */
    @Inject(method = "updateLightTexture(F)V", at = @At("HEAD"))
    private void alumite$forceUpdateForFullbright(float partialTicks, CallbackInfo callbackInfo) {
        boolean enabled = ModuleRegistry.INSTANCE.isEnabled(FullbrightModule.class);
        if (enabled || previousFullbright) {
            this.updateLightTexture = true;
        }
        previousFullbright = enabled;
    }

    @ModifyArg(method = "updateLightTexture(F)V", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/buffers/Std140Builder;putFloat(F)Lcom/mojang/blaze3d/buffers/Std140Builder;", ordinal = 4), index = 0)
    private float alumite$noDarknessWhenFullbright(float darknessScale) {
        return ModuleRegistry.INSTANCE.isEnabled(FullbrightModule.class) ? 0.0F : darknessScale;
    }

    /**
     * Replaces the sky light colour with the fullbright brightness while the module is enabled.
     *
     * @param skyLightRgb the packed RGB sky light colour from the environment attributes
     * @param original the vanilla conversion of the packed colour to a vector
     * @return the colour vector written into the lightmap uniform
     */
    @WrapOperation(method = "updateLightTexture(F)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/ARGB;vector3fFromRGB24(I)Lorg/joml/Vector3f;"))
    private Vector3f alumite$fullbrightAmbientColor(int skyLightRgb, Operation<Vector3f> original) {
        if (!ModuleRegistry.INSTANCE.isEnabled(FullbrightModule.class)) {
            return original.call(skyLightRgb);
        }
        float brightness = ModuleRegistry.INSTANCE.getModule(FullbrightModule.class).map(module -> module.getBrightness().getValue().floatValue()).orElse(1.0F);
        return new Vector3f(brightness, brightness, brightness);
    }
}

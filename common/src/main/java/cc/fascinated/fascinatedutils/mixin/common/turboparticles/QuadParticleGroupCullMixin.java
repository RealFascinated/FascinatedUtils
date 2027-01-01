package cc.fascinated.fascinatedutils.mixin.common.turboparticles;

import cc.fascinated.fascinatedutils.systems.turboparticles.QuadParticleExtractHooks;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.particle.QuadParticleGroup;
import net.minecraft.client.particle.SingleQuadParticle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(QuadParticleGroup.class)
public class QuadParticleGroupCullMixin {
    @Unique
    private static final QuadParticleExtractHooks ALUMITE$HOOKS = new QuadParticleExtractHooks();

    // Runs after vanilla's own test, so the culled flag is only read for particles on screen.
    @ModifyExpressionValue(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/culling/Frustum;pointInFrustum(DDD)Z"))
    private boolean alumite$skipCulledParticle(boolean inFrustum, @Local SingleQuadParticle particle) {
        return ALUMITE$HOOKS.keepsExtraction(inFrustum, particle);
    }
}

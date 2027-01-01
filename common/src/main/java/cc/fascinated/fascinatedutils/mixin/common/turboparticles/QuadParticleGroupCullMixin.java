package cc.fascinated.fascinatedutils.mixin.common.turboparticles;

import cc.fascinated.fascinatedutils.client.runtime.AlumiteRuntime;
import cc.fascinated.fascinatedutils.common.culling.visibility.Cullable;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.particle.QuadParticleGroup;
import net.minecraft.client.particle.SingleQuadParticle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(QuadParticleGroup.class)
public class QuadParticleGroupCullMixin {

    // Runs after vanilla's own test, so the culled flag is only read for particles on screen.
    @ModifyExpressionValue(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/culling/Frustum;pointInFrustum(DDD)Z"))
    private boolean alumite$skipCulledParticle(boolean inFrustum, @Local SingleQuadParticle particle) {
        return inFrustum && !(((Cullable) particle).alumite$isCulled() && AlumiteRuntime.INSTANCE.getTurboParticles().isHidingCulled());
    }
}

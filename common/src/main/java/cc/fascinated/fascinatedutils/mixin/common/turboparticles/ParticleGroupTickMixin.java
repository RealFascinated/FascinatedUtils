package cc.fascinated.fascinatedutils.mixin.common.turboparticles;

import cc.fascinated.fascinatedutils.systems.turboparticles.ParticleTickGuard;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleGroup;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ParticleGroup.class)
public class ParticleGroupTickMixin {
    @Unique
    private static final ParticleTickGuard ALUMITE$GUARD = new ParticleTickGuard();

    @WrapOperation(method = "tickParticles", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/particle/ParticleGroup;tickParticle(Lnet/minecraft/client/particle/Particle;)V"))
    private void alumite$dropFailingParticle(ParticleGroup<?> group, Particle particle, Operation<Void> original) {
        ALUMITE$GUARD.tick(particle, () -> original.call(group, particle));
    }
}

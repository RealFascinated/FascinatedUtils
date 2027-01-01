package cc.fascinated.fascinatedutils.mixin.common.turboparticles;

import cc.fascinated.fascinatedutils.systems.turboparticles.ParticleTickGuard;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.TrackingEmitter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(TrackingEmitter.class)
public class TrackingEmitterMixin {
    @Unique
    private static final ParticleTickGuard ALUMITE$GUARD = new ParticleTickGuard();

    @WrapMethod(method = "tick")
    private void alumite$dropFailingEmitter(Operation<Void> original) {
        ALUMITE$GUARD.tick((Particle) (Object) this, original::call);
    }
}

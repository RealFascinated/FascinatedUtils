package cc.fascinated.fascinatedutils.mixin.common.turboparticles;

import net.minecraft.client.particle.Particle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Exposes the positions a particle is drawn between.
 */
@Mixin(Particle.class)
public interface ParticlePositionAccessor {

    @Accessor("x")
    double alumite$getX();

    @Accessor("y")
    double alumite$getY();

    @Accessor("z")
    double alumite$getZ();

    @Accessor("xo")
    double alumite$getOldX();

    @Accessor("yo")
    double alumite$getOldY();

    @Accessor("zo")
    double alumite$getOldZ();
}

package cc.fascinated.fascinatedutils.systems.turboparticles;

import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.particlefilter.MinecraftParticleFilter;
import cc.fascinated.fascinatedutils.systems.modules.impl.particlefilter.ParticleFilterModule;
import net.minecraft.core.particles.ParticleType;

/**
 * Applies the particle filter module to particle types as the game creates them. Holds the resolved filter so the
 * module is looked up once rather than on every particle.
 */
public class ParticleFilterHooks {
    private MinecraftParticleFilter particleFilter;

    /**
     * Returns whether the particle filter blocks a particle type from being created.
     *
     * @param particleType the type of the particle being created
     * @return true when the filter is enabled and blocks this particle type
     */
    public boolean blocksParticleType(ParticleType<?> particleType) {
        if (particleFilter == null) {
            particleFilter = ModuleRegistry.INSTANCE.getModule(ParticleFilterModule.class).map(MinecraftParticleFilter::new).orElse(null);
        }
        return particleFilter != null && particleFilter.isEnabled() && particleFilter.isParticleTypeBlocked(particleType);
    }
}

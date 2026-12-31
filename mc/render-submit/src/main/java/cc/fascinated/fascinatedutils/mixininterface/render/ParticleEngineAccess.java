package cc.fascinated.fascinatedutils.mixininterface.render;

import net.minecraft.client.particle.ParticleGroup;
import net.minecraft.client.particle.ParticleRenderType;

import java.util.Map;

/**
 * Exposes the particle engine's live render groups so cull passes can snapshot every particle.
 */
public interface ParticleEngineAccess {

    /**
     * @return the engine's live particles, grouped by render type
     */
    Map<ParticleRenderType, ParticleGroup<?>> getParticles();
}

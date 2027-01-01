package cc.fascinated.fascinatedutils.systems.turboparticles;

import cc.fascinated.fascinatedutils.client.runtime.AlumiteRuntime;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.client.particle.Particle;

/**
 * Keeps one failing particle from ending the particle tick for all the others. Particles tick beside the main thread
 * while turbo particles is on, so a race with the level can make a tick throw that would never fail in vanilla.
 */
@Slf4j
public class ParticleTickGuard {

    /**
     * Ticks one particle and removes it when that fails. With turbo particles off, failures pass through as in vanilla.
     *
     * @param particle the particle being ticked
     * @param tick     the vanilla tick of that particle
     */
    public void tick(Particle particle, Runnable tick) {
        try {
            tick.run();
        } catch (RuntimeException exception) {
            if (!AlumiteRuntime.INSTANCE.getTurboParticles().isEnabled()) {
                throw exception;
            }
            log.warn("Dropped a particle that failed to tick: {}", particle, exception);
            particle.remove();
        }
    }
}

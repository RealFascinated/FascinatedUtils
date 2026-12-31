package cc.fascinated.fascinatedutils.systems.turboparticles;

import cc.fascinated.fascinatedutils.client.runtime.AlumiteRuntime;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.particlefilter.MinecraftParticleFilter;
import cc.fascinated.fascinatedutils.systems.modules.impl.particlefilter.ParticleFilterModule;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.Camera;
import net.minecraft.client.particle.ParticleGroup;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.core.particles.ParticleOptions;

import java.util.Map;

/**
 * The turbo particle and particle filter behaviour of the particle engine. The engine mixin only hooks its methods and
 * delegates here, so the behaviour is written once for every game version.
 */
public class ParticleEngineHooks {
    private MinecraftParticleFilter particleFilter;

    /**
     * Returns whether the particle filter blocks a particle type from being created.
     *
     * @param options the options of the particle being created
     * @return true when the filter is enabled and blocks this particle type
     */
    public boolean blocksParticle(ParticleOptions options) {
        if (particleFilter == null) {
            particleFilter = ModuleRegistry.INSTANCE.getModule(ParticleFilterModule.class).map(MinecraftParticleFilter::new).orElse(null);
        }
        return particleFilter != null && particleFilter.isEnabled() && particleFilter.isParticleTypeBlocked(options.getType());
    }

    /**
     * Runs the engine's particle tick on the async ticker while turbo particles are enabled, or on the calling thread
     * (timed) when they are not.
     *
     * @param original the vanilla particle tick
     */
    public void tick(Operation<Void> original) {
        if (!AlumiteRuntime.INSTANCE.getTurboParticles().isEnabled()) {
            AlumiteRuntime.INSTANCE.getTurboParticles().getAsyncTicker().await();
            AlumiteRuntime.INSTANCE.getTurboParticles().getAsyncTicker().timed(original::call);
            return;
        }
        AlumiteRuntime.INSTANCE.getTurboParticles().getAsyncTicker().submit(original::call);
    }

    /**
     * Waits for the async particle tick to finish before code reads or replaces the engine's particle state.
     */
    public void awaitTick() {
        AlumiteRuntime.INSTANCE.getTurboParticles().getAsyncTicker().await();
    }

    /**
     * Publishes this frame's particle cull snapshot and requests a cull pass on the module's cadence, or clears the
     * snapshots when the frame cannot be handed off. Rendering reads every particle, so the async tick is finished first.
     *
     * @param camera the camera the frame is extracted for
     * @param frustum the view frustum of the frame
     * @param particles the particle groups of the engine, keyed by render type
     */
    public void extract(Camera camera, Frustum frustum, Map<ParticleRenderType, ParticleGroup<?>> particles) {
        awaitTick();
        if (!AlumiteRuntime.INSTANCE.getTurboParticles().isEnabled()) {
            return;
        }

        ParticleCullTask cullTask = AlumiteRuntime.INSTANCE.getTurboParticles().getCullTask();
        if (cullTask == null) {
            return;
        }

        if (!cullTask.handOffFrame(camera, frustum)) {
            cullTask.clearSnapshots();
            return;
        }

        // Particles only move on client ticks, so a snapshot is published and a pass requested on the cadence set by
        // the module instead of every frame.
        if (AlumiteRuntime.INSTANCE.getTurboParticles().claimTickSnapshot()) {
            cullTask.publishParticleCullSnapshotFromGroups(particles.values());
            cullTask.requestCull();
        }
    }
}

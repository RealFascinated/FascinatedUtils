package cc.fascinated.fascinatedutils.systems.turboparticles;

import cc.fascinated.fascinatedutils.common.culling.AbstractCullTask;
import cc.fascinated.fascinatedutils.common.culling.CullGameState;
import cc.fascinated.fascinatedutils.common.culling.CullThreadLifecycle;
import cc.fascinated.fascinatedutils.debug.perf.core.PerfProbe;
import cc.fascinated.fascinatedutils.event.impl.ClientTickEvent;
import cc.fascinated.fascinatedutils.event.impl.lifecycle.ClientStartedEvent;
import cc.fascinated.fascinatedutils.event.impl.lifecycle.ClientStoppingEvent;
import cc.fascinated.fascinatedutils.systems.settings.Settings;
import lombok.Getter;
import meteordevelopment.orbit.EventHandler;

/**
 * Turbo Particles: background frustum + occlusion culling for billboard particles.
 */
public class TurboParticles {
    // Particles move every tick, but their occlusion state changes slowly, so a pass every other tick halves the cull
    // cost with at most one tick of extra latency.
    private static final int CULL_SNAPSHOT_CAPTURE_RATE_TICKS = 2;
    private static final PerfProbe.Counter PARTICLES_CONSIDERED_COUNTER = PerfProbe.INSTANCE.counter("turbo_particles.considered");
    private static final PerfProbe.Counter PARTICLES_CULLED_COUNTER = PerfProbe.INSTANCE.counter("turbo_particles.culled");

    private int tickCounter;
    private int snapshotTick = -1;
    private int captureTickCounter;
    @Getter
    private final AsyncParticleTicker asyncTicker = new AsyncParticleTicker();
    private final CullGameState gameState = new CullGameState();
    private final Settings settings;
    private final CullThreadLifecycle<ParticleCullTask> cullLifecycle;

    /**
     * Creates the culling lifecycle, which only runs its cull thread while the setting is on and supported.
     *
     * @param settings the global settings holding the turbo particles toggle
     */
    public TurboParticles(Settings settings) {
        this.settings = settings;
        cullLifecycle = new CullThreadLifecycle<>(() -> settings.getTurboParticles().isEnabled() && !settings.getTurboParticles().isLocked(), gameState::inWorld, () -> new ParticleCullTask(AbstractCullTask.createOcclusionCulling(), gameState::inWorld, gameState::paused), "FascinatedUtils-ParticleCulling", () -> {
            snapshotTick = -1;
            captureTickCounter = 0;
        });
    }

    /**
     * Fast gate for mixins: avoids walking {@link Settings} for every particle; refreshed each client tick.
     */
    public boolean isEnabled() {
        return cullLifecycle.isEnabled();
    }

    public ParticleCullTask getCullTask() {
        return cullLifecycle.getTask();
    }

    public boolean isCullThreadAlive() {
        return cullLifecycle.isThreadAlive();
    }

    /**
     * Claims the particle snapshot slot for this tick.
     *
     * @return true when a snapshot should be published and a pass requested this tick
     */
    public boolean claimTickSnapshot() {
        if (snapshotTick == tickCounter) {
            return false;
        }
        snapshotTick = tickCounter;
        return captureTickCounter++ % CULL_SNAPSHOT_CAPTURE_RATE_TICKS == 0;
    }

    @EventHandler
    private void alumite$onClientStarted(ClientStartedEvent event) {
        cullLifecycle.onClientStarted();
    }

    @EventHandler
    private void alumite$onClientTick(ClientTickEvent event) {
        tickCounter++;
        cullLifecycle.onClientTick();

        ParticleCullTask cullTask = cullLifecycle.getTask();
        if (cullTask != null && cullLifecycle.isEnabled()) {
            PARTICLES_CONSIDERED_COUNTER.add(cullTask.getConsideredParticleCount());
            PARTICLES_CULLED_COUNTER.add(cullTask.getCulledParticleCount());
        }
    }

    @EventHandler
    private void alumite$onClientStopping(ClientStoppingEvent event) {
        cullLifecycle.onClientStopping();
    }
}

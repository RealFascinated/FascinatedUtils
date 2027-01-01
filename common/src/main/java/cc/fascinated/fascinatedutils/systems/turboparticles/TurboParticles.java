package cc.fascinated.fascinatedutils.systems.turboparticles;

import cc.fascinated.fascinatedutils.common.culling.thread.CullThreadLifecycle;
import cc.fascinated.fascinatedutils.common.culling.visibility.ExtractionCounter;
import cc.fascinated.fascinatedutils.event.impl.ClientTickEvent;
import cc.fascinated.fascinatedutils.event.impl.lifecycle.ClientStartedEvent;
import cc.fascinated.fascinatedutils.event.impl.lifecycle.ClientStoppingEvent;
import cc.fascinated.fascinatedutils.platform.client.view.ClientView;
import cc.fascinated.fascinatedutils.platform.client.player.PlayerView;
import cc.fascinated.fascinatedutils.systems.settings.Settings;
import lombok.Getter;
import lombok.Setter;
import meteordevelopment.orbit.EventHandler;

import java.util.function.BooleanSupplier;

/**
 * Turbo Particles: background occlusion culling for billboard particles.
 */
public class TurboParticles {
    // New particles are visible until a snapshot includes them, so copying the list every other tick only delays culling.
    private static final int CULL_SNAPSHOT_CAPTURE_RATE_TICKS = 2;

    private int tickCounter;
    private int passTick = -1;
    private int captureTickCounter;

    /**
     * Whether culled particles are left out of the frame being extracted. Set once per frame on the render thread.
     */
    @Getter
    @Setter
    private boolean hidingCulled = false;
    @Getter
    private final AsyncParticleTicker asyncTicker = new AsyncParticleTicker();
    /**
     * Counts the particles vanilla extracts for drawing, published once per frame.
     */
    @Getter
    private final ExtractionCounter particleCounter = new ExtractionCounter();
    private final CullThreadLifecycle<ParticleCullTask> cullLifecycle;

    /**
     * Creates the culling lifecycle, which only runs its cull thread while the setting is on and supported.
     *
     * @param settings the global settings holding the turbo particles toggle
     * @param clientView supplies whether a world is loaded and whether the game is paused
     * @param playerView supplies whether a local player exists, since a level alone is not enough to cull
     */
    public TurboParticles(Settings settings, ClientView clientView, PlayerView playerView) {
        BooleanSupplier inWorld = () -> clientView.inWorld() && playerView.present();
        cullLifecycle = new CullThreadLifecycle<>(() -> settings.getTurboParticles().isEnabled() && !settings.getTurboParticles().isLocked(), inWorld, () -> new ParticleCullTask(inWorld, clientView::isPaused), "FascinatedUtils-ParticleCulling", () -> {
            passTick = -1;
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
     * Claims this tick's cull pass.
     *
     * @return true the first time it is called in a client tick
     */
    public boolean claimTick() {
        if (passTick == tickCounter) {
            return false;
        }
        passTick = tickCounter;
        return true;
    }

    /**
     * Claims the snapshot slot of the current tick's pass.
     *
     * @return true when the particle list should be copied again for this pass
     */
    public boolean claimSnapshot() {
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
    }

    @EventHandler
    private void alumite$onClientStopping(ClientStoppingEvent event) {
        cullLifecycle.onClientStopping();
    }
}

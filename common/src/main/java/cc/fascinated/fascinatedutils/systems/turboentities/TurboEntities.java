package cc.fascinated.fascinatedutils.systems.turboentities;

import cc.fascinated.fascinatedutils.common.culling.CullCounters;
import cc.fascinated.fascinatedutils.common.culling.visibility.ExtractionCounter;
import cc.fascinated.fascinatedutils.common.culling.thread.CullThreadLifecycle;
import cc.fascinated.fascinatedutils.event.impl.ClientTickEvent;
import cc.fascinated.fascinatedutils.event.impl.lifecycle.ClientStartedEvent;
import cc.fascinated.fascinatedutils.event.impl.lifecycle.ClientStoppingEvent;
import cc.fascinated.fascinatedutils.platform.client.ClientAccess;
import cc.fascinated.fascinatedutils.platform.client.view.ClientView;
import cc.fascinated.fascinatedutils.platform.client.player.PlayerView;
import cc.fascinated.fascinatedutils.systems.settings.Settings;
import lombok.Getter;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.core.SectionPos;
import net.minecraft.world.phys.Vec3;

import java.util.function.BooleanSupplier;

public class TurboEntities {
    // Rebuild entity + block-entity cull snapshots only every N client ticks to spread chunk/entity scan cost.
    private static final int CULL_SNAPSHOT_CAPTURE_RATE_TICKS = 5;

    public final CullCounters signCounters = new CullCounters();

    /**
     * Counts the entities vanilla extracts for drawing, published once per frame.
     */
    @Getter
    private final ExtractionCounter entityCounter = new ExtractionCounter();

    /**
     * Counts the block entities vanilla extracts for drawing, published once per frame.
     */
    @Getter
    private final ExtractionCounter blockEntityCounter = new ExtractionCounter();

    private int cullSnapshotTickCounter;
    private long snapshotChunk;
    private final CullThreadLifecycle<EntitiesCullTask> cullLifecycle;

    /**
     * Creates the culling lifecycle, which only runs its cull thread while the setting is on and supported.
     *
     * @param settings the global settings holding the turbo entities toggle
     * @param clientView supplies whether a world is loaded and whether the game is paused
     * @param playerView supplies whether a local player exists, since a level alone is not enough to cull
     */
    public TurboEntities(Settings settings, ClientView clientView, PlayerView playerView) {
        BooleanSupplier inWorld = () -> clientView.inWorld() && playerView.present();
        cullLifecycle = new CullThreadLifecycle<>(() -> settings.getTurboEntities().isEnabled() && !settings.getTurboEntities().isLocked(), inWorld, () -> new EntitiesCullTask(inWorld, clientView::isPaused), "FascinatedUtils-TurboEntitiesCull", () -> cullSnapshotTickCounter = 0);
    }

    /**
     * Duration of the most recent cull snapshot capture on the client thread.
     */
    @Getter
    private volatile long lastSnapshotNanos = 0L;

    /**
     * Fast gate for mixins: avoids walking {@link Settings} on every block entity / entity call.
     */
    public boolean isEnabled() {
        return cullLifecycle.isEnabled();
    }

    public EntitiesCullTask getCullTask() {
        return cullLifecycle.getTask();
    }

    public boolean isCullThreadAlive() {
        return cullLifecycle.isThreadAlive();
    }

    public void snapshotAndResetRenderFrameCounters() {
        signCounters.snapshotAndReset();
    }

    /**
     * Publishes the finished frame's drawn entity and block entity counts and starts the next frame.
     */
    public void advanceExtractionCounters() {
        entityCounter.advance();
        blockEntityCounter.advance();
    }

    @EventHandler
    private void alumite$onClientStarted(ClientStartedEvent event) {
        cullLifecycle.onClientStarted();
    }

    @EventHandler
    private void alumite$onClientTick(ClientTickEvent event) {
        cullLifecycle.onClientTick();

        EntitiesCullTask cullTask = cullLifecycle.getTask();
        if (cullTask != null && cullLifecycle.isEnabled()) {
            Vec3 cameraPosition = ClientAccess.mainCamera().position();
            long cameraChunk = SectionPos.asLong(SectionPos.posToSectionCoord(cameraPosition.x), 0, SectionPos.posToSectionCoord(cameraPosition.z));
            if (cullSnapshotTickCounter++ % CULL_SNAPSHOT_CAPTURE_RATE_TICKS == 0 || cameraChunk != snapshotChunk) {
                snapshotChunk = cameraChunk;
                Minecraft client = Minecraft.getInstance();
                long snapshotNanosStart = System.nanoTime();
                cullTask.publishEntityCullSnapshotFromWorld(client);
                cullTask.publishBlockEntityCullSnapshotFromWorld(client, cameraPosition);
                lastSnapshotNanos = System.nanoTime() - snapshotNanosStart;
            }
            // Entities move and blocks change every tick, so a mob walking into view must not wait for the next snapshot.
            cullTask.requestCull();
        }
    }

    @EventHandler
    private void alumite$onClientStopping(ClientStoppingEvent event) {
        cullLifecycle.onClientStopping();
    }
}

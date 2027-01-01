package cc.fascinated.fascinatedutils.systems.turboparticles;

import cc.fascinated.fascinatedutils.common.culling.thread.AbstractCullTask;
import cc.fascinated.fascinatedutils.common.culling.snapshot.CullSnapshotBuffers;
import cc.fascinated.fascinatedutils.common.culling.visibility.Cullable;
import cc.fascinated.fascinatedutils.mixin.common.turboparticles.ParticleGroupAccessor;
import cc.fascinated.fascinatedutils.mixin.common.turboparticles.ParticlePositionAccessor;
import lombok.Getter;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleGroup;
import net.minecraft.client.particle.SingleQuadParticle;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.BooleanSupplier;

public class ParticleCullTask extends AbstractCullTask {
    private static final int OCCLUSION_RANGE = 64;

    // Quads are rotated to face the camera, so their corners reach up to the diagonal of the quad.
    private static final double QUAD_DIAGONAL = Math.sqrt(2.0);
    private static final double BOX_MARGIN = 0.1;

    private static final int SLEEP_DELAY = 20;
    private static final long FRUSTUM_COPY_INTERVAL_NANOS = 20_000_000L;

    private final CullSnapshotBuffers<Particle> particleSnapshots = new CullSnapshotBuffers<>();
    @Getter
    private volatile int consideredParticleCount = 0;
    @Getter
    private volatile int culledParticleCount = 0;

    /**
     * Creates the particle cull task.
     *
     * @param inWorld whether a level and player are loaded
     * @param paused  whether the game is paused
     */
    public ParticleCullTask(BooleanSupplier inWorld, BooleanSupplier paused) {
        super(OCCLUSION_RANGE, inWorld, paused, SLEEP_DELAY, FRUSTUM_COPY_INTERVAL_NANOS);
    }

    @Override
    protected void resetCulledFlags() {
        uncullPublished(particleSnapshots);
    }

    /**
     * Drops the published snapshot so its particles, and the level they reference, can be collected. Called from the
     * main thread when there is no level to cull for.
     */
    public void clearSnapshots() {
        particleSnapshots.clear();
        consideredParticleCount = 0;
        culledParticleCount = 0;
    }

    /**
     * To be called from the Main Thread (typically in a mixin or client tick).
     * Copies particles currently active in the ParticleManager.
     */
    private void collectCullable(Iterable<? extends Particle> particles, ArrayList<Particle> target) {
        for (Particle particle : particles) {
            if (particle instanceof SingleQuadParticle && particle instanceof Cullable) {
                target.add(particle);
            }
        }
    }

    @Override
    protected void cullSnapshots() {
        List<Particle> particles = particleSnapshots.acquire();
        try {
            if (!particles.isEmpty()) {
                resetOcclusionCache();
                cullParticles(particles);
            }
        } finally {
            particleSnapshots.release();
        }
    }

    /**
     * Gathers every particle from the engine's render groups and publishes them as the next cull snapshot.
     * Called from the main thread before particle extraction.
     *
     * @param groups the particle engine's render groups
     */
    public void publishParticleCullSnapshotFromGroups(Collection<ParticleGroup<?>> groups) {
        ArrayList<Particle> snapshot = particleSnapshots.beginPublish();
        for (ParticleGroup<?> group : groups) {
            try {
                collectCullable(((ParticleGroupAccessor<?>) group).getParticles(), snapshot);
            } catch (Exception exception) {
                logFailureOnce("Particle group", exception);
            }
        }
        particleSnapshots.publish(snapshot);
    }

    private void cullParticles(List<Particle> snapshot) {
        CullTally tally = cullSnapshot(snapshot, "Particle", (particle, cullable) -> {
            // The drawn position, not the bounding box: particles that fly along a path never move their box.
            ParticlePositionAccessor position = (ParticlePositionAccessor) particle;
            double particleX = position.alumite$getX();
            double particleY = position.alumite$getY();
            double particleZ = position.alumite$getZ();
            // Covers the step being drawn and one more like it, since the next pass runs a little after the next tick.
            double reachX = Math.abs(particleX - position.alumite$getOldX());
            double reachY = Math.abs(particleY - position.alumite$getOldY());
            double reachZ = Math.abs(particleZ - position.alumite$getOldZ());
            SingleQuadParticle quad = (SingleQuadParticle) particle;
            double halfSize = Math.max(quad.getQuadSize(0.0F), Math.max(quad.getQuadSize(1.0F), quad.getQuadSize(2.0F))) * QUAD_DIAGONAL + BOX_MARGIN;
            cullable.alumite$setCulled(!isVisible(particleX - reachX - halfSize, particleY - reachY - halfSize, particleZ - reachZ - halfSize, particleX + reachX + halfSize, particleY + reachY + halfSize, particleZ + reachZ + halfSize));
            return true;
        });
        consideredParticleCount = tally.considered();
        culledParticleCount = tally.culled();
    }
}

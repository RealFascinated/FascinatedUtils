package cc.fascinated.fascinatedutils.common.culling.thread;

import cc.fascinated.fascinatedutils.common.culling.snapshot.CullSnapshotBuffers;
import cc.fascinated.fascinatedutils.common.culling.visibility.Cullable;
import cc.fascinated.fascinatedutils.common.culling.visibility.FrustumView;
import cc.fascinated.fascinatedutils.common.culling.visibility.OcclusionProvider;
import cc.fascinated.fascinatedutils.mixin.common.culling.FrustumAccess;
import com.logisticscraft.occlusionculling.OcclusionCullingInstance;
import com.logisticscraft.occlusionculling.cache.ArrayOcclusionCache;
import com.logisticscraft.occlusionculling.util.Vec3d;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.LockSupport;
import java.util.function.BooleanSupplier;

/**
 * Background worker that culls a published snapshot against the latest camera and frustum handed over by the render thread.
 */
@Slf4j
public abstract class AbstractCullTask implements CullWorker {
    /**
     * Boxes larger than this on any axis are never culled.
     */
    private static final double BOX_SIZE_LIMIT = 64.0;

    // The occlusion cache has no slot for the outermost two blocks of its range, and the library reports boxes without a
    // slot as hidden.
    private static final int UNUSABLE_RANGE = 2;

    // Flags are only used while the camera is this close to where they were computed. Passes follow the camera within
    // milliseconds, so only a jump (perspective switch, teleport, spectating) or a very slow pass exceeds it.
    private static final double TRUSTED_CAMERA_DISTANCE_SQ = 1.0;

    private final OcclusionProvider blocks = new OcclusionProvider();
    private final OcclusionCullingInstance culling;
    private final int occlusionReach;
    private final BooleanSupplier inWorld;
    private final BooleanSupplier paused;
    private final Vec3d aabbMin = new Vec3d(0, 0, 0);
    private final Vec3d aabbMax = new Vec3d(0, 0, 0);
    private final Vec3d cameraVec3d = new Vec3d(0, 0, 0);
    private final long sleepMillis;
    private final long frustumCopyIntervalNanos;
    private final Set<String> loggedFailures = ConcurrentHashMap.newKeySet();
    private volatile boolean running = true;
    private final AtomicBoolean requestCull = new AtomicBoolean(false);
    private volatile Thread cullThread = null;
    private volatile boolean inGame = false;
    private volatile CullFrame frame = new CullFrame(Vec3.ZERO, null);
    private FrustumView passFrustum = null;
    private boolean cameraInsideBlock = false;
    private int cameraBlockX;
    private int cameraBlockY;
    private int cameraBlockZ;
    private volatile Vec3 trustedCamera = null;
    @Getter
    private volatile long lastPassNanos = 0L;
    @Getter(AccessLevel.PROTECTED)
    private Vec3 lastCameraPos = Vec3.ZERO;
    private long lastFrustumCopyNanos = 0L;

    /**
     * Creates a cull task.
     *
     * @param occlusionRange          how far occlusion is tested, in blocks; anything beyond it stays visible
     * @param inWorld                 whether a level and player are loaded; the worker idles and hands off nothing otherwise
     * @param paused                  whether the game is paused; the worker keeps its last culled flags while paused
     * @param sleepMillis             how long the worker sleeps between camera checks
     * @param frustumCopyIntervalNanos minimum time between frustum copies taken from the render thread
     */
    protected AbstractCullTask(int occlusionRange, BooleanSupplier inWorld, BooleanSupplier paused, int sleepMillis, long frustumCopyIntervalNanos) {
        // The aabbExpansion of 0 matters: isVisible already passes the exact block range it wants tested.
        this.culling = new OcclusionCullingInstance(occlusionRange, blocks, new ArrayOcclusionCache(occlusionRange), 0.0);
        this.occlusionReach = occlusionRange - UNUSABLE_RANGE;
        this.inWorld = inWorld;
        this.paused = paused;
        this.sleepMillis = sleepMillis;
        this.frustumCopyIntervalNanos = frustumCopyIntervalNanos;
    }

    @Override
    public void run() {
        cullThread = Thread.currentThread();
        try {
            runLoop();
        } finally {
            // Whatever was hidden must render again once this worker is gone; the next worker starts from visible.
            resetCulledFlags();
        }
    }

    private void runLoop() {
        while (running && Minecraft.getInstance().isRunning()) {
            try {
                // Woken early by requestCull(); otherwise polls for camera movement every sleepMillis.
                LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(sleepMillis));
                if (Thread.currentThread().isInterrupted()) {
                    break;
                }
                // While the game is paused nothing moves, so keep the last culled flags instead of re-running passes.
                if (!inGame || paused.getAsBoolean()) {
                    continue;
                }

                CullFrame frameSnap = frame;
                Vec3 cameraSnap = frameSnap.camera();
                if (requestCull.getAndSet(false) || !cameraSnap.equals(lastCameraPos)) {
                    cullPass(cameraSnap, frameSnap.frustum());
                }
            } catch (Throwable throwable) {
                // A failed pass must not end the thread, or everything keeps its last culled flag forever.
                log.warn("{} cull pass failed: {}", getClass().getSimpleName(), throwable.toString());
            }
        }
    }

    /**
     * Runs one occlusion and frustum pass over the published snapshots, using the frustum of the latest handed-over frame.
     *
     * @param cameraPosition the camera position to cull from
     */
    public void cullPass(Vec3 cameraPosition) {
        cullPass(cameraPosition, frame.frustum());
    }

    /**
     * Runs one occlusion and frustum pass over the published snapshots.
     *
     * @param cameraPosition the camera position to cull from
     * @param frustum        the frustum matching the camera position, or null to skip the frustum test
     */
    public void cullPass(Vec3 cameraPosition, Frustum frustum) {
        // One view per pass keeps the per-subject box test on the interface instead of a cast to the accessor.
        passFrustum = frustum == null ? null : (minX, minY, minZ, maxX, maxY, maxZ) -> ((FrustumAccess) frustum).alumite$cubeInFrustum(minX, minY, minZ, maxX, maxY, maxZ);
        if (!trustsFlagsFrom(cameraPosition.x, cameraPosition.y, cameraPosition.z)) {
            // The camera jumped: until this pass is done the flags mix both places, so nothing may be hidden.
            trustedCamera = null;
        }
        lastCameraPos = cameraPosition;
        cameraVec3d.set(cameraPosition.x, cameraPosition.y, cameraPosition.z);
        long passStart = System.nanoTime();
        blocks.beginPass();
        try {
            cameraBlockX = Mth.floor(cameraPosition.x);
            cameraBlockY = Mth.floor(cameraPosition.y);
            cameraBlockZ = Mth.floor(cameraPosition.z);
            cameraInsideBlock = blocks.isOpaqueFullCube(cameraBlockX, cameraBlockY, cameraBlockZ);
            cullSnapshots();
        } finally {
            blocks.endPass();
        }
        trustedCamera = cameraPosition;
        long passEnd = System.nanoTime();
        lastPassNanos = passEnd - passStart;
    }

    /**
     * Whether the culled flags may hide anything in a frame seen from this position. They are only valid close to the
     * camera position of the last completed pass.
     *
     * @param cameraX the camera x position of the frame
     * @param cameraY the camera y position of the frame
     * @param cameraZ the camera z position of the frame
     * @return true when the culled flags match what this camera sees
     */
    public boolean trustsFlagsFrom(double cameraX, double cameraY, double cameraZ) {
        Vec3 trusted = trustedCamera;
        return trusted != null && trusted.distanceToSqr(cameraX, cameraY, cameraZ) <= TRUSTED_CAMERA_DISTANCE_SQ;
    }

    /**
     * Culls the currently published snapshots, reading the camera through {@link #getLastCameraPos()}.
     */
    protected abstract void cullSnapshots();

    /**
     * Marks every subject in the published snapshots as visible. Runs on the cull thread when it exits.
     */
    protected abstract void resetCulledFlags();

    /**
     * Marks every {@link Cullable} in the published snapshot of a buffer as visible.
     *
     * @param buffers the snapshot buffers to reset
     * @param <T>     the snapshot element type
     */
    protected static <T> void uncullPublished(CullSnapshotBuffers<T> buffers) {
        List<T> snapshot = buffers.acquire();
        try {
            for (T subject : snapshot) {
                if (subject instanceof Cullable cullable) {
                    cullable.alumite$setCulled(false);
                }
            }
        } finally {
            buffers.release();
        }
    }

    /**
     * Hands the cull thread the camera and a private copy of the frustum, taken at most once per cull interval. The camera
     * and frustum are published together so a pass never mixes a new camera with an old frustum. Marks the worker as out of
     * game when there is no level or player.
     *
     * @param renderCamera the render thread's camera
     * @param liveFrustum  the render thread's frustum
     * @return true when the frame was handed over, false when not in a level
     */
    public boolean handOffFrame(Camera renderCamera, Frustum liveFrustum) {
        if (!inWorld.getAsBoolean()) {
            inGame = false;
            return false;
        }

        inGame = true;
        long now = System.nanoTime();
        if (now - lastFrustumCopyNanos >= frustumCopyIntervalNanos) {
            lastFrustumCopyNanos = now;
            frame = new CullFrame(renderCamera.position(), new Frustum(liveFrustum));
        }
        return true;
    }

    /**
     * Asks the cull thread for one pass as soon as it wakes. Requests do not queue: repeated calls before the next pass
     * collapse into a single pass.
     */
    public void requestCull() {
        this.requestCull.set(true);
        Thread worker = cullThread;
        if (worker != null) {
            LockSupport.unpark(worker);
        }
    }

    public void stop() {
        this.running = false;
        Thread worker = cullThread;
        if (worker != null) {
            LockSupport.unpark(worker);
        }
    }

    /**
     * Tests a box given by its corners against the occlusion culler.
     *
     * <p>A box outside the frustum is reported visible without tracing rays: vanilla skips it by itself, and it must not
     * stay hidden when the camera turns towards it before the next pass.
     *
     * @param minX the box minimum x
     * @param minY the box minimum y
     * @param minZ the box minimum z
     * @param maxX the box maximum x
     * @param maxY the box maximum y
     * @param maxZ the box maximum z
     * @return false only when solid blocks hide the whole box
     */
    protected boolean isVisible(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        if (cameraInsideBlock || !(maxX - minX <= BOX_SIZE_LIMIT && maxY - minY <= BOX_SIZE_LIMIT && maxZ - minZ <= BOX_SIZE_LIMIT)) {
            return true;
        }

        if (passFrustum != null) {
            int intersection = passFrustum.cubeInFrustum(minX, minY, minZ, maxX, maxY, maxZ);
            if (intersection != -2 && intersection != -1) {
                return true;
            }
        }

        int fromX = Mth.floor(minX);
        int fromY = Mth.floor(minY);
        int fromZ = Mth.floor(minZ);
        int toX = Mth.floor(maxX);
        int toY = Mth.floor(maxY);
        int toZ = Mth.floor(maxZ);
        if (!isInReach(fromX, toX, cameraBlockX) || !isInReach(fromY, toY, cameraBlockY) || !isInReach(fromZ, toZ, cameraBlockZ)) {
            return true;
        }

        // Nothing can be seen inside a solid layer, but the culler calls any block visible whose face is. Without this, a
        // box reaching into the wall or floor it touches would count as visible through that wall.
        while (fromY <= toY && isSolid(fromX, fromY, fromZ, toX, fromY, toZ)) {
            fromY++;
        }
        while (fromY <= toY && isSolid(fromX, toY, fromZ, toX, toY, toZ)) {
            toY--;
        }
        if (fromY > toY) {
            return false;
        }
        while (fromX <= toX && isSolid(fromX, fromY, fromZ, fromX, toY, toZ)) {
            fromX++;
        }
        while (fromX <= toX && isSolid(toX, fromY, fromZ, toX, toY, toZ)) {
            toX--;
        }
        while (fromZ <= toZ && isSolid(fromX, fromY, fromZ, toX, toY, fromZ)) {
            fromZ++;
        }
        while (fromZ <= toZ && isSolid(fromX, fromY, toZ, toX, toY, toZ)) {
            toZ--;
        }

        aabbMin.set(fromX + 0.5, fromY + 0.5, fromZ + 0.5);
        aabbMax.set(toX + 0.5, toY + 0.5, toZ + 0.5);
        return culling.isAABBVisible(aabbMin, aabbMax, cameraVec3d);
    }

    private boolean isInReach(int from, int to, int cameraBlock) {
        return cameraBlock - from <= occlusionReach && to - cameraBlock <= occlusionReach;
    }

    private boolean isSolid(int fromX, int fromY, int fromZ, int toX, int toY, int toZ) {
        for (int blockX = fromX; blockX <= toX; blockX++) {
            for (int blockZ = fromZ; blockZ <= toZ; blockZ++) {
                for (int blockY = fromY; blockY <= toY; blockY++) {
                    if (!blocks.isOpaqueFullCube(blockX, blockY, blockZ)) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    /**
     * Resets the occlusion cache; call once per pass before testing boxes.
     */
    protected void resetOcclusionCache() {
        culling.resetCache();
    }

    private record CullFrame(Vec3 camera, Frustum frustum) {
    }

    /**
     * Counts from one cull pass over a snapshot.
     *
     * @param considered how many subjects took part in the pass
     * @param culled     how many of those subjects ended up culled
     */
    protected record CullTally(int considered, int culled) {
    }

    /**
     * Culling decision for one snapshot subject.
     *
     * @param <T> the snapshot element type
     */
    @FunctionalInterface
    protected interface CullDecision<T> {
        /**
         * Sets the culled flag of one subject.
         *
         * @param subject  the snapshot element
         * @param cullable the same element, already known to be {@link Cullable}
         * @return true when the subject takes part in the tally, false when it is skipped
         * @throws Exception when the decision fails
         */
        boolean decide(T subject, Cullable cullable) throws Exception;
    }

    /**
     * Applies one culling decision to every {@link Cullable} in a snapshot and tallies the outcome.
     *
     * <p>A decision that throws marks its subject visible and logs the failure once. The subject still counts as
     * considered, but never as culled.
     *
     * @param snapshot    the snapshot to walk
     * @param subjectName the subject name used in the failure log
     * @param decision    the culling decision for one subject
     * @param <T>         the snapshot element type
     * @return how many subjects were considered and how many of those were culled
     */
    protected <T> CullTally cullSnapshot(List<T> snapshot, String subjectName, CullDecision<T> decision) {
        int considered = 0;
        int culled = 0;
        for (T subject : snapshot) {
            if (!(subject instanceof Cullable cullable)) {
                continue;
            }
            try {
                if (!decision.decide(subject, cullable)) {
                    continue;
                }
            } catch (Throwable exception) {
                // Fail visible: one bad subject must not stay hidden or abort the pass for the rest.
                cullable.alumite$setCulled(false);
                logFailureOnce(subjectName, exception);
            }
            considered++;
            if (cullable.alumite$isCulled()) {
                culled++;
            }
        }
        return new CullTally(considered, culled);
    }

    /**
     * Logs a cull failure at debug level, once per subject and exception type.
     *
     * @param subject   what was being culled
     * @param exception the failure
     */
    protected void logFailureOnce(String subject, Throwable exception) {
        if (loggedFailures.add(subject + exception.getClass().getName())) {
            log.debug("{} cull failed: {}", subject, exception.toString());
        }
    }
}

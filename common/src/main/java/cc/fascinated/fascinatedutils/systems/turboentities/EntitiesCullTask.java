package cc.fascinated.fascinatedutils.systems.turboentities;

import net.minecraft.core.SectionPos;
import cc.fascinated.fascinatedutils.common.culling.thread.AbstractCullTask;
import cc.fascinated.fascinatedutils.common.culling.snapshot.CullSnapshotBuffers;
import lombok.Getter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.DisplaySlot;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

public class EntitiesCullTask extends AbstractCullTask {
    /**
     * View distance of a block entity renderer that does not override it. Only these are culled; vanilla never draws them
     * farther away.
     */
    private static final int BLOCK_ENTITY_VIEW_DISTANCE = 64;

    /**
     * Chunk radius around the camera's chunk that covers {@link #BLOCK_ENTITY_VIEW_DISTANCE} plus one chunk of movement.
     */
    private static final int BLOCK_ENTITY_CHUNK_RADIUS = 5;

    private static final int OCCLUSION_RANGE = 128;

    // The margin vanilla adds around an entity for its own frustum test, since models stick out of their boxes.
    private static final double ENTITY_BOX_MARGIN = 0.5;

    // Chest lids, shulker lids, banners and bells reach into the neighbouring blocks.
    private static final int BLOCK_ENTITY_BOX_MARGIN = 1;

    private static final int SLEEP_DELAY = 10;
    private static final long FRUSTUM_COPY_INTERVAL_NANOS = 10_000_000L;

    private final CullSnapshotBuffers<Entity> entitySnapshots = new CullSnapshotBuffers<>();
    private final CullSnapshotBuffers<BlockEntity> blockEntitySnapshots = new CullSnapshotBuffers<>();
    @Getter
    private volatile int consideredEntityCount = 0;
    @Getter
    private volatile int culledEntityCount = 0;
    @Getter
    private volatile int consideredBlockEntityCount = 0;
    @Getter
    private volatile int culledBlockEntityCount = 0;

    /**
     * Creates the entity cull task.
     *
     * @param inWorld whether a level and player are loaded
     * @param paused  whether the game is paused
     */
    public EntitiesCullTask(BooleanSupplier inWorld, BooleanSupplier paused) {
        super(OCCLUSION_RANGE, inWorld, paused, SLEEP_DELAY, FRUSTUM_COPY_INTERVAL_NANOS);
    }

    @Override
    protected void cullSnapshots() {
        List<Entity> entities = entitySnapshots.acquire();
        List<BlockEntity> blockEntities = blockEntitySnapshots.acquire();
        try {
            if (!entities.isEmpty() || !blockEntities.isEmpty()) {
                resetOcclusionCache();
                cullEntities(entities);
                cullBlockEntities(blockEntities);
            }
        } finally {
            entitySnapshots.release();
            blockEntitySnapshots.release();
        }
    }

    @Override
    protected void resetCulledFlags() {
        uncullPublished(entitySnapshots);
        uncullPublished(blockEntitySnapshots);
    }

    /**
     * Copies the client level {@code entitiesForRendering()} iterable on the main thread.
     *
     * @param client Minecraft client
     */
    public void publishEntityCullSnapshotFromWorld(Minecraft client) {
        if (client.level == null) {
            entitySnapshots.clear();
            return;
        }
        ArrayList<Entity> snapshot = entitySnapshots.beginPublish();
        for (Entity entity : client.level.entitiesForRendering()) {
            snapshot.add(entity);
        }
        entitySnapshots.publish(snapshot);
    }

    /**
     * Collects the block entities near the camera on the main thread (matches vanilla client tick / world access
     * expectations).
     *
     * @param client         Minecraft client
     * @param cameraPosition the camera position to collect around
     */
    public void publishBlockEntityCullSnapshotFromWorld(Minecraft client, Vec3 cameraPosition) {
        if (client.level == null) {
            blockEntitySnapshots.clear();
            return;
        }
        int chunkRadius = Math.min(client.options.getEffectiveRenderDistance(), BLOCK_ENTITY_CHUNK_RADIUS);
        ArrayList<BlockEntity> snapshot = blockEntitySnapshots.beginPublish();
        int cameraChunkX = SectionPos.posToSectionCoord(cameraPosition.x);
        int cameraChunkZ = SectionPos.posToSectionCoord(cameraPosition.z);
        for (int chunkX = -chunkRadius; chunkX <= chunkRadius; chunkX++) {
            for (int chunkZ = -chunkRadius; chunkZ <= chunkRadius; chunkZ++) {
                LevelChunk chunk = client.level.getChunk(cameraChunkX + chunkX, cameraChunkZ + chunkZ);
                snapshot.addAll(chunk.getBlockEntities().values());
            }
        }
        blockEntitySnapshots.publish(snapshot);
    }

    /**
     * Whether a block entity is close enough to be in the cull snapshot. Farther ones may still carry the flag of an older
     * pass, so it must be ignored.
     *
     * @param blockEntity    the block entity to check
     * @param cameraPosition the camera position of the frame
     * @return true when the block entity's culled flag is kept up to date
     */
    public boolean isInBlockEntityRange(BlockEntity blockEntity, Vec3 cameraPosition) {
        return blockEntity.getBlockPos().closerToCenterThan(cameraPosition, BLOCK_ENTITY_VIEW_DISTANCE);
    }

    private void cullEntities(List<Entity> snapshot) {
        Minecraft client = Minecraft.getInstance();
        boolean showsScores = client.level != null && client.level.getScoreboard().getDisplayObjective(DisplaySlot.BELOW_NAME) != null;
        CullTally tally = cullSnapshot(snapshot, "Entity", (entity, cullable) -> {
            boolean drawnAnyway = drawsOutsideBox(entity) || client.shouldEntityAppearGlowing(entity) || showsScores && entity instanceof Player;
            cullable.alumite$setCulled(!drawnAnyway && isHidden(client, entity));
            return true;
        });
        consideredEntityCount = tally.considered();
        culledEntityCount = tally.culled();
    }

    /**
     * Whether vanilla may draw part of an entity away from its box, where an occlusion test of the box says nothing.
     *
     * @param entity the entity to check
     * @return true when the entity must not be culled
     */
    private boolean drawsOutsideBox(Entity entity) {
        // A vehicle and its riders are visible together, so a ride chain is never culled piecemeal.
        if (entity.isVehicle() || entity.isPassenger()) {
            return true;
        }
        // Displays are moved and scaled by their transformation. Invisible entities and markers mostly exist to show an item
        // whose model can be any size.
        if (entity instanceof Display || entity.isInvisible() || entity instanceof ArmorStand armorStand && armorStand.isMarker()) {
            return true;
        }
        // Leashes and beams reach from the entity to somewhere else, and a teleporting shulker is drawn at its old place.
        return entity instanceof Leashable leashable && leashable.mayBeLeashed()
                || entity instanceof Guardian guardian && guardian.hasActiveAttackTarget()
                || entity instanceof EndCrystal endCrystal && endCrystal.getBeamTarget() != null
                || entity instanceof Shulker shulker && shulker.getRenderPosition(0.0F) != null;
    }

    private boolean isHidden(Minecraft client, Entity entity) {
        Vec3 camera = getLastCameraPos();
        if (!entity.shouldRender(camera.x, camera.y, camera.z)) {
            // Too far for vanilla to draw, so there is nothing to trace rays for.
            return false;
        }
        EntityRenderer<?, ?> renderer = client.getEntityRenderDispatcher().getRenderer(entity);
        if (!(renderer instanceof EntityRendererAccess rendererAccess) || !rendererAccess.alumite$affectedByCulling(entity) || rendererAccess.alumite$showsName(entity, entity.distanceToSqr(camera))) {
            return false;
        }
        // Frames are drawn between the old and the current position, so the box covers both.
        AABB box = rendererAccess.alumite$getCullingBox(entity).expandTowards(entity.xOld - entity.getX(), entity.yOld - entity.getY(), entity.zOld - entity.getZ()).inflate(ENTITY_BOX_MARGIN);
        return !isVisible(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ);
    }

    private void cullBlockEntities(List<BlockEntity> snapshot) {
        CullTally tally = cullSnapshot(snapshot, "Block entity", (blockEntity, cullable) -> {
            BlockEntityRenderer<?, ?> renderer = Minecraft.getInstance().getBlockEntityRenderDispatcher().getRenderer(blockEntity);
            if (renderer == null) {
                cullable.alumite$setCulled(false);
                return false;
            }
            // A renderer with its own view distance or off-screen drawing draws beams or boxes far outside its block.
            if (renderer.shouldRenderOffScreen() || renderer.getViewDistance() != BLOCK_ENTITY_VIEW_DISTANCE || !isInBlockEntityRange(blockEntity, getLastCameraPos())) {
                cullable.alumite$setCulled(false);
                return true;
            }
            BlockPos pos = blockEntity.getBlockPos();
            cullable.alumite$setCulled(!isVisible(pos.getX() - BLOCK_ENTITY_BOX_MARGIN, pos.getY() - BLOCK_ENTITY_BOX_MARGIN, pos.getZ() - BLOCK_ENTITY_BOX_MARGIN, pos.getX() + BLOCK_ENTITY_BOX_MARGIN, pos.getY() + BLOCK_ENTITY_BOX_MARGIN, pos.getZ() + BLOCK_ENTITY_BOX_MARGIN));
            return true;
        });
        consideredBlockEntityCount = tally.considered();
        culledBlockEntityCount = tally.culled();
    }
}

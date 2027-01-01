package cc.fascinated.fascinatedutils.debug.integration.tests.entity;

import cc.fascinated.fascinatedutils.common.culling.visibility.Cullable;
import cc.fascinated.fascinatedutils.platform.client.ClientAccess;
import cc.fascinated.fascinatedutils.systems.turboentities.EntitiesCullTask;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Checks the turbo cull result against line of sight. In every scene, an entity in front of the camera with a clear
 * line of sight to both its eye and its box center must never be culled. Of the sheep whose box center is hidden behind
 * the nametags scene's bedrock wall, none with a visible name may be culled, since vanilla shows name tags through walls,
 * and at least 90% of the unnamed ones must be (terrain-hidden sheep are not checked, since terrain hiding the center does
 * not mean the whole box is hidden). A failed check throws, so the test reports FAILED.
 */
public class CullCorrectnessTest {
    private static final double WALL_Z = 16;
    private static final double REQUIRED_CULLED_FRACTION = 0.9;
    private static final double MAX_CHECK_DISTANCE = 48;
    private static final double MIN_FORWARD_DOT = 0.8;

    /**
     * Checks visible subjects and sheep occluded by the test wall.
     *
     * @param wallPresent whether the scene placed sheep behind a bedrock wall
     */
    public void verify(boolean wallPresent) {
        Minecraft minecraft = Minecraft.getInstance();
        EntitiesCullTask cullTask = new EntitiesCullTask(() -> Minecraft.getInstance().level != null && Minecraft.getInstance().player != null, () -> Minecraft.getInstance().isPaused());
        cullTask.publishEntityCullSnapshotFromWorld(minecraft);
        Camera camera = ClientAccess.mainCamera();
        Vec3 cameraPosition = camera.position();
        cullTask.publishBlockEntityCullSnapshotFromWorld(minecraft, cameraPosition);
        Vec3 forward = Vec3.directionFromRotation(camera.xRot(), camera.yRot());

        List<Entity> clearlyVisible = new ArrayList<>();
        List<Sheep> sheepBehindWall = new ArrayList<>();
        List<Sheep> namedSheepBehindWall = new ArrayList<>();
        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity == minecraft.player) {
                continue;
            }
            Vec3 center = entity.getBoundingBox().getCenter();
            boolean centerBlocked = isBlocked(minecraft, cameraPosition, center);
            if (entity instanceof Sheep sheep && sheep.getZ() > WALL_Z && isBehindWall(minecraft, cameraPosition, center)) {
                (sheep.isCustomNameVisible() ? namedSheepBehindWall : sheepBehindWall).add(sheep);
                continue;
            }
            Vec3 offset = center.subtract(cameraPosition);
            double distance = offset.length();
            if (distance > MAX_CHECK_DISTANCE || distance < 1e-3 || offset.scale(1 / distance).dot(forward) < MIN_FORWARD_DOT) {
                continue;
            }
            if (!centerBlocked && !isBlocked(minecraft, cameraPosition, entity.getEyePosition())) {
                clearlyVisible.add(entity);
            }
        }

        if (wallPresent ? sheepBehindWall.isEmpty() || namedSheepBehindWall.isEmpty() : clearlyVisible.isEmpty()) {
            throw new AssertionError(wallPresent ? "Need both named and unnamed sheep behind the wall" : "No visible entities");
        }
        cullTask.cullPass(cameraPosition);

        int wronglyCulled = 0;
        for (Entity entity : clearlyVisible) {
            if (isCulled(entity)) {
                wronglyCulled++;
            }
        }
        if (wronglyCulled > 0) {
            throw new IllegalStateException("cull_correctness: " + wronglyCulled + " of " + clearlyVisible.size() + " clearly visible entities were culled");
        }

        for (Sheep sheep : namedSheepBehindWall) {
            if (isCulled(sheep)) {
                throw new IllegalStateException("cull_correctness: a sheep with a visible name tag was culled behind the wall");
            }
        }
        if (sheepBehindWall.isEmpty()) {
            return;
        }
        int culledBehindWall = 0;
        for (Sheep sheep : sheepBehindWall) {
            if (isCulled(sheep)) {
                culledBehindWall++;
            }
        }
        if (culledBehindWall < sheepBehindWall.size() * REQUIRED_CULLED_FRACTION) {
            throw new IllegalStateException("cull_correctness: culled " + culledBehindWall + " of " + sheepBehindWall.size() + " sheep behind the wall, need 90%");
        }
    }

    private static boolean isCulled(Entity entity) {
        return entity instanceof Cullable cullable && cullable.alumite$isCulled();
    }

    private static boolean isBehindWall(Minecraft minecraft, Vec3 from, Vec3 to) {
        BlockHitResult hit = minecraft.level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, minecraft.player));
        return hit.getType() == HitResult.Type.BLOCK && minecraft.level.getBlockState(hit.getBlockPos()).is(Blocks.BEDROCK);
    }

    private static boolean isBlocked(Minecraft minecraft, Vec3 from, Vec3 to) {
        BlockHitResult hit = minecraft.level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, minecraft.player));
        return hit.getType() == HitResult.Type.BLOCK;
    }
}

package cc.fascinated.fascinatedutils.systems.turboentities.extract;

import cc.fascinated.fascinatedutils.client.runtime.AlumiteRuntime;
import cc.fascinated.fascinatedutils.common.culling.visibility.Cullable;
import cc.fascinated.fascinatedutils.platform.client.ClientAccess;
import cc.fascinated.fascinatedutils.systems.turboentities.EntitiesCullTask;
import cc.fascinated.fascinatedutils.systems.turboentities.TurboEntities;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * Turbo entities' extraction gate: answers whether an entity is extracted as an invisible placeholder, and hands each
 * frame's camera and frustum to the cull task. The extract mixin only hooks the vanilla methods and delegates here.
 */
public class EntityExtractHooks {
    // Shared by every culled entity: nothing writes to a state after extraction, and an invisible interaction draws nothing.
    private final EntityRenderState invisibleState;

    // Camera position of the frame being extracted, so each entity does not re-read it through the game renderer.
    private Vec3 frameCameraPos;

    /**
     * Creates the hooks with the placeholder state the version builds for culled entities.
     *
     * @param invisibleState the shared invisible render state returned for culled entities
     */
    public EntityExtractHooks(EntityRenderState invisibleState) {
        this.invisibleState = invisibleState;
    }

    /**
     * Returns the placeholder state an entity must be extracted as, or {@code null} when it extracts normally.
     *
     * @param entity the entity vanilla is about to extract
     * @return the shared invisible state for a culled or out-of-range entity, otherwise {@code null}
     */
    public EntityRenderState placeholderStateFor(Entity entity) {
        if (!AlumiteRuntime.INSTANCE.getTurboEntities().isEnabled()) {
            return null;
        }

        // Vanilla requires a real AvatarRenderState for the local player, so it must never get the placeholder.
        if (entity == Minecraft.getInstance().player) {
            return null;
        }

        Double maxDistSq = TurboEntities.getRenderDistanceCapSq(entity);
        if (maxDistSq != null) {
            Vec3 cameraPos = frameCameraPos;
            if (cameraPos == null) {
                cameraPos = ClientAccess.mainCamera().position();
            }
            if (entity.distanceToSqr(cameraPos.x, cameraPos.y, cameraPos.z) > maxDistSq) {
                return invisibleState;
            }
        }

        if (!(entity instanceof Cullable cullable)) {
            return null;
        }
        return cullable.alumite$isCulled() ? invisibleState : null;
    }

    /**
     * Records the frame's camera and frustum at the start of visible-entity extraction, and hands the frame to the
     * cull task when turbo entities is on.
     *
     * @param camera the camera the frame is extracted for
     * @param frustum the view frustum of the frame
     */
    public void beginVisibleEntities(Camera camera, Frustum frustum) {
        frameCameraPos = camera.position();
        if (!AlumiteRuntime.INSTANCE.getTurboEntities().isEnabled()) {
            return;
        }

        TurboEntities module = AlumiteRuntime.INSTANCE.getTurboEntities();
        module.setViewFrustum(frustum);
        EntitiesCullTask cullTask = module.getCullTask();
        if (cullTask == null) {
            return;
        }

        if (!cullTask.handOffFrame(camera, frustum)) {
            return;
        }

        module.snapshotAndResetRenderFrameCounters();
    }
}

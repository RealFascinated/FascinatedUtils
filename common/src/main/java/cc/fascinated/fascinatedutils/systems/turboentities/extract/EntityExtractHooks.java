package cc.fascinated.fascinatedutils.systems.turboentities.extract;

import cc.fascinated.fascinatedutils.client.runtime.AlumiteRuntime;
import cc.fascinated.fascinatedutils.common.culling.visibility.ShadowPass;
import cc.fascinated.fascinatedutils.systems.turboentities.EntitiesCullTask;
import cc.fascinated.fascinatedutils.systems.turboentities.TurboEntities;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.culling.Frustum;

/**
 * Hands each frame's camera and frustum to the entity cull task. The extract mixin only hooks the vanilla method and
 * delegates here.
 */
public class EntityExtractHooks {
    private final ShadowPass shadowPass = new ShadowPass();

    /**
     * Hands the frame to the cull task at the start of visible-entity extraction when turbo entities is on.
     *
     * @param camera the camera the frame is extracted for
     * @param frustum the view frustum of the frame
     */
    public void beginVisibleEntities(Camera camera, Frustum frustum) {
        TurboEntities turboEntities = AlumiteRuntime.INSTANCE.getTurboEntities();
        if (!turboEntities.isEnabled() || shadowPass.isActive()) {
            return;
        }

        EntitiesCullTask cullTask = turboEntities.getCullTask();
        if (cullTask != null && cullTask.handOffFrame(camera, frustum)) {
            turboEntities.snapshotAndResetRenderFrameCounters();
        }
    }
}

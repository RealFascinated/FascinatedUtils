package cc.fascinated.fascinatedutils.systems.turboentities.extract;

import cc.fascinated.fascinatedutils.client.runtime.AlumiteRuntime;
import cc.fascinated.fascinatedutils.common.culling.visibility.Cullable;
import cc.fascinated.fascinatedutils.common.culling.visibility.ShadowPass;
import cc.fascinated.fascinatedutils.systems.turboentities.EntitiesCullTask;
import net.minecraft.world.entity.Entity;

/**
 * Turbo entities' per-entity render gate, asked by the dispatcher before an entity is extracted. The dispatch mixin only
 * hooks the vanilla check and delegates here.
 */
public class EntityRenderHooks {
    private final ShadowPass shadowPass = new ShadowPass();

    /**
     * Returns whether an entity is skipped before its frustum test, section lookup and extraction. Entities on their first
     * tick are never skipped so vanilla still seeds their previous position.
     *
     * @param entity the entity the dispatcher is asked about
     * @param camX the camera x position of the frame
     * @param camY the camera y position of the frame
     * @param camZ the camera z position of the frame
     * @return true when the entity should not be rendered this frame
     */
    public boolean skipsRender(Entity entity, double camX, double camY, double camZ) {
        if (!(entity instanceof Cullable cullable) || !cullable.alumite$isCulled() || entity.tickCount == 0) {
            return false;
        }
        if (!AlumiteRuntime.INSTANCE.getTurboEntities().isEnabled() || shadowPass.isActive()) {
            return false;
        }
        EntitiesCullTask cullTask = AlumiteRuntime.INSTANCE.getTurboEntities().getCullTask();
        return cullTask != null && cullTask.trustsFlagsFrom(camX, camY, camZ);
    }
}

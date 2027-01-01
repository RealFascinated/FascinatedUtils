package cc.fascinated.fascinatedutils.systems.turboentities;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;

public interface EntityRendererAccess {

    boolean alumite$affectedByCulling(Entity entity);

    AABB alumite$getCullingBox(Entity entity);

    /**
     * Asks the renderer whether it draws a name tag, which vanilla shows through walls.
     *
     * @param entity the entity to check
     * @param distanceToCameraSq the squared distance from the camera to the entity
     * @return true when the renderer shows the entity's name
     */
    boolean alumite$showsName(Entity entity, double distanceToCameraSq);
}

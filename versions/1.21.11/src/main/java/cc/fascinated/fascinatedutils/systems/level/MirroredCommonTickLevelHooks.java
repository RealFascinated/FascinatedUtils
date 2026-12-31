package cc.fascinated.fascinatedutils.systems.level;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InterpolationHandler;

/**
 * Client level hooks for a version without {@code Entity.commonTick()}. The minimal tick of a culled entity runs the body
 * that method has on the other versions, so interpolation, invulnerability and the tick counter still advance.
 */
public class MirroredCommonTickLevelHooks extends ClientLevelHooks {

    /**
     * Mirrors the common tick of a version without {@code Entity.commonTick()}: the invulnerability countdown, the old
     * position and rotation snapshot, the interpolation step and the tick counter.
     *
     * @param entity the culled entity to tick
     */
    @Override
    protected void commonTick(Entity entity) {
        if (entity.invulnerableTime > 0) {
            entity.invulnerableTime--;
        }
        entity.setOldPosAndRot();
        InterpolationHandler interpolation = entity.getInterpolation();
        if (interpolation != null) {
            interpolation.interpolate();
        }
        entity.tickCount++;
    }
}

package cc.fascinated.fascinatedutils.systems.level;

import net.minecraft.world.entity.Entity;

/**
 * Client level hooks for a version whose {@code Entity.commonTick()} exists, so a culled entity runs the vanilla tick.
 */
public class VanillaCommonTickLevelHooks extends ClientLevelHooks {

    /**
     * Runs the vanilla common tick of a culled entity.
     *
     * @param entity the culled entity to tick
     */
    @Override
    protected void commonTick(Entity entity) {
        entity.commonTick();
    }
}

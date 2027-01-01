package cc.fascinated.fascinatedutils.mixin.levelpartialtick.turboentities;

import cc.fascinated.fascinatedutils.systems.turboentities.EntityRendererAccess;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin<T extends Entity> implements EntityRendererAccess {

    @Shadow
    protected abstract boolean affectedByCulling(T entity);

    @Shadow
    protected abstract AABB getBoundingBoxForCulling(T entity, float partialTicks);

    @Shadow
    protected abstract boolean shouldShowName(T entity, double distanceToCameraSq);

    @Override
    @SuppressWarnings("unchecked")
    public boolean alumite$affectedByCulling(Entity entity) {
        return affectedByCulling((T) entity);
    }

    @Override
    @SuppressWarnings("unchecked")
    public AABB alumite$getCullingBox(Entity entity) {
        return getBoundingBoxForCulling((T) entity, 1.0F);
    }

    @Override
    @SuppressWarnings("unchecked")
    public boolean alumite$showsName(Entity entity, double distanceToCameraSq) {
        return shouldShowName((T) entity, distanceToCameraSq);
    }
}

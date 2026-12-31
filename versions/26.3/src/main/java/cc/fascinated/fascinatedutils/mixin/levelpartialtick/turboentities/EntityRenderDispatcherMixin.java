package cc.fascinated.fascinatedutils.mixin.levelpartialtick.turboentities;

import cc.fascinated.fascinatedutils.systems.turboentities.extract.EntityRenderHooks;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderDispatcher.class)
public class EntityRenderDispatcherMixin {
    @Unique
    private static final EntityRenderHooks ALUMITE$HOOKS = new EntityRenderHooks();

    // Vanilla asks this once per entity before extracting it. Answering false for a culled entity skips the frustum test,
    // the section lookup, the render state extraction and the submit that would otherwise run for something that draws nothing.
    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private <E extends Entity> void alumite$skipCulledEntity(E entity, Frustum culler, double camX, double camY, double camZ, float partialTicks, CallbackInfoReturnable<Boolean> info) {
        if (ALUMITE$HOOKS.skipsRender(entity, camX, camY, camZ)) {
            info.setReturnValue(false);
        }
    }
}

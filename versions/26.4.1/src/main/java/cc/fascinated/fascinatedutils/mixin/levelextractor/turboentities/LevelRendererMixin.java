package cc.fascinated.fascinatedutils.mixin.levelextractor.turboentities;

import cc.fascinated.fascinatedutils.systems.turboentities.extract.EntityExtractHooks;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LevelExtractor.class)
public class LevelRendererMixin {
    @Unique
    private static final EntityExtractHooks ALUMITE$HOOKS = new EntityExtractHooks(alumite$createInvisibleState());

    @Inject(method = "extractEntity", at = @At("HEAD"), cancellable = true)
    private void alumite$extractEntity(Entity entity, float partialTickTime, CallbackInfoReturnable<EntityRenderState> info) {
        EntityRenderState placeholderState = ALUMITE$HOOKS.placeholderStateFor(entity);
        if (placeholderState != null) {
            info.setReturnValue(placeholderState);
        }
    }

    @Inject(method = "extractVisibleEntities", at = @At("HEAD"))
    private void alumite$extractVisibleEntities(Camera camera, Frustum frustum, DeltaTracker deltaTracker, LevelRenderState output, CallbackInfo info) {
        ALUMITE$HOOKS.beginVisibleEntities(camera, frustum);
    }

    @Unique
    private static EntityRenderState alumite$createInvisibleState() {
        EntityRenderState state = new EntityRenderState();
        state.entityType = EntityTypes.INTERACTION;
        state.isInvisible = true;
        return state;
    }
}

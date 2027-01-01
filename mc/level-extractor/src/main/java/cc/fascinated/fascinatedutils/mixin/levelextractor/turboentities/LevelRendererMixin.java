package cc.fascinated.fascinatedutils.mixin.levelextractor.turboentities;

import cc.fascinated.fascinatedutils.platform.client.ClientAccess;
import cc.fascinated.fascinatedutils.client.runtime.AlumiteRuntime;
import cc.fascinated.fascinatedutils.common.culling.visibility.Cullable;
import cc.fascinated.fascinatedutils.systems.turboentities.EntitiesCullTask;
import cc.fascinated.fascinatedutils.systems.turboentities.TurboEntities;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LevelExtractor.class)
public class LevelRendererMixin {
    // Shared by every culled entity: nothing writes to a state after extraction, and an invisible interaction draws nothing.
    @Unique
    private static final EntityRenderState ALUMITE$INVISIBLE_STATE = alumite$createInvisibleState();

    // Camera position of the frame being extracted, so each entity does not re-read it through the game renderer.
    @Unique
    private Vec3 alumite$frameCameraPos;

    @Inject(method = "extractEntity", at = @At("HEAD"), cancellable = true)
    private void alumite$extractEntity(Entity entity, float partialTickTime, CallbackInfoReturnable<EntityRenderState> info) {
        if (!AlumiteRuntime.INSTANCE.getTurboEntities().isEnabled()) {
            return;
        }

        // Vanilla requires a real AvatarRenderState for the local player, so it must never get the placeholder.
        if (entity == Minecraft.getInstance().player) {
            return;
        }

        Double maxDistSq = TurboEntities.getRenderDistanceCapSq(entity);
        if (maxDistSq != null) {
            Vec3 cameraPos = alumite$frameCameraPos;
            if (cameraPos == null) {
                cameraPos = ClientAccess.mainCamera().position();
            }
            if (entity.distanceToSqr(cameraPos.x, cameraPos.y, cameraPos.z) > maxDistSq) {
                info.setReturnValue(ALUMITE$INVISIBLE_STATE);
                return;
            }
        }

        if (!(entity instanceof Cullable cullable)) {
            return;
        }

        if (cullable.alumite$isCulled()) {
            info.setReturnValue(ALUMITE$INVISIBLE_STATE);
        }
    }

    @Inject(method = "extractVisibleEntities", at = @At("HEAD"))
    private void alumite$extractVisibleEntities(Camera camera, Frustum frustum, DeltaTracker deltaTracker, LevelRenderState output, CallbackInfo info) {
        alumite$frameCameraPos = camera.position();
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

    @Unique
    private static EntityRenderState alumite$createInvisibleState() {
        EntityRenderState state = new EntityRenderState();
        state.entityType = EntityTypes.INTERACTION;
        state.isInvisible = true;
        return state;
    }
}

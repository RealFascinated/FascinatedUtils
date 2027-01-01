package cc.fascinated.fascinatedutils.mixin.rendersubmit.camera;

import cc.fascinated.fascinatedutils.platform.client.camera.ClientFovPost;
import cc.fascinated.fascinatedutils.systems.modules.impl.freelook.FreelookCamera;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
public class CameraMixin {
    @Unique
    private static final FreelookCamera ALUMITE$FREELOOK = new FreelookCamera();
    @Unique
    private static final ClientFovPost ALUMITE$CLIENT_FOV = new ClientFovPost();

    @Redirect(method = "alignWithEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getViewYRot(F)F"))
    private float alumite$redirectViewYRot(Entity entity, float partialTick) {
        return ALUMITE$FREELOOK.viewYaw(entity, partialTick);
    }

    @Redirect(method = "alignWithEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getViewXRot(F)F"))
    private float alumite$redirectViewXRot(Entity entity, float partialTick) {
        return ALUMITE$FREELOOK.viewPitch(entity, partialTick);
    }

    @Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true)
    private void alumite$postClientFov(float partialTicks, CallbackInfoReturnable<Float> callbackInfo) {
        callbackInfo.setReturnValue(ALUMITE$CLIENT_FOV.applyClientFov(partialTicks, true, callbackInfo.getReturnValue()));
    }
}

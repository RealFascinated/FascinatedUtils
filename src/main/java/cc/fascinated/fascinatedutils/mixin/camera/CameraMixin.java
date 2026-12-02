package cc.fascinated.fascinatedutils.mixin.camera;

import cc.fascinated.fascinatedutils.event.FascinatedEventBus;
import cc.fascinated.fascinatedutils.event.impl.render.ClientFovEvent;
import cc.fascinated.fascinatedutils.systems.modules.Module;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.freelook.FreelookModule;
import net.minecraft.client.Camera;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
public class CameraMixin {

    @Redirect(method = "alignWithEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getViewYRot(F)F"))
    private float alumite$redirectViewYRot(Entity entity, float partialTick) {
        FreelookModule module = ModuleRegistry.INSTANCE.getModule(FreelookModule.class).filter(Module::isEnabled).filter(FreelookModule::isFreelookActive).orElse(null);
        if (module == null) {
            return entity.getViewYRot(partialTick);
        }
        return entity.getViewYRot(partialTick) + module.getFreelookYaw();
    }

    @Redirect(method = "alignWithEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getViewXRot(F)F"))
    private float alumite$redirectViewXRot(Entity entity, float partialTick) {
        FreelookModule module = ModuleRegistry.INSTANCE.getModule(FreelookModule.class).filter(Module::isEnabled).filter(FreelookModule::isFreelookActive).orElse(null);
        if (module == null) {
            return entity.getViewXRot(partialTick);
        }
        return Mth.clamp(entity.getViewXRot(partialTick) + module.getFreelookPitch(), -90f, 90f);
    }

    @Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true)
    private void alumite$postClientFov(float partialTicks, CallbackInfoReturnable<Float> cir) {
        Camera camera = (Camera) (Object) this;
        float vanillaFov = cir.getReturnValue();
        ClientFovEvent event = new ClientFovEvent(camera, partialTicks, true, vanillaFov);
        FascinatedEventBus.INSTANCE.post(event);
        cir.setReturnValue(event.fovDegrees());
    }
}

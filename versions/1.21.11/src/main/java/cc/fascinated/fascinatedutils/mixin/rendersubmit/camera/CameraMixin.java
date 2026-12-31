package cc.fascinated.fascinatedutils.mixin.rendersubmit.camera;

import cc.fascinated.fascinatedutils.systems.modules.Module;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.freelook.FreelookModule;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Applies freelook yaw and pitch to the camera's view rotation. On 1.21.11 the view rotation is read inside
 * {@link Camera#setup} rather than a separate alignment method, and both reads are redirected.
 */
@Mixin(Camera.class)
public class CameraMixin {

    /**
     * Adds the freelook yaw offset to the entity's view yaw while freelook is active.
     *
     * @param entity the entity the camera follows
     * @param partialTick the partial tick of the frame
     * @return the view yaw in degrees
     */
    @Redirect(method = "setup", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getViewYRot(F)F"))
    private float alumite$redirectViewYRot(Entity entity, float partialTick) {
        FreelookModule module = ModuleRegistry.INSTANCE.getModule(FreelookModule.class).filter(Module::isEnabled).filter(FreelookModule::isFreelookActive).orElse(null);
        if (module == null) {
            return entity.getViewYRot(partialTick);
        }
        return entity.getViewYRot(partialTick) + module.getFreelookYaw();
    }

    /**
     * Adds the freelook pitch offset to the entity's view pitch while freelook is active, clamped to the vertical range.
     *
     * @param entity the entity the camera follows
     * @param partialTick the partial tick of the frame
     * @return the view pitch in degrees
     */
    @Redirect(method = "setup", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getViewXRot(F)F"))
    private float alumite$redirectViewXRot(Entity entity, float partialTick) {
        FreelookModule module = ModuleRegistry.INSTANCE.getModule(FreelookModule.class).filter(Module::isEnabled).filter(FreelookModule::isFreelookActive).orElse(null);
        if (module == null) {
            return entity.getViewXRot(partialTick);
        }
        return Math.clamp(entity.getViewXRot(partialTick) + module.getFreelookPitch(), -90f, 90f);
    }
}

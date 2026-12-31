package cc.fascinated.fascinatedutils.systems.modules.impl.freelook;

import cc.fascinated.fascinatedutils.systems.modules.Module;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import net.minecraft.world.entity.Entity;

/**
 * Applies the freelook offsets to the view rotation the camera follows an entity with. The camera hooks read the entity's
 * view rotation through these methods while freelook is active.
 */
public class FreelookCamera {

    /**
     * Returns the entity's view yaw with the freelook yaw offset added while freelook is active.
     *
     * @param entity the entity the camera follows
     * @param partialTick the partial tick of the frame
     * @return the view yaw in degrees
     */
    public float viewYaw(Entity entity, float partialTick) {
        FreelookModule module = freelookModule();
        if (module == null) {
            return entity.getViewYRot(partialTick);
        }
        return entity.getViewYRot(partialTick) + module.getFreelookYaw();
    }

    /**
     * Returns the entity's view pitch with the freelook pitch offset added while freelook is active, clamped to the
     * vertical range.
     *
     * @param entity the entity the camera follows
     * @param partialTick the partial tick of the frame
     * @return the view pitch in degrees
     */
    public float viewPitch(Entity entity, float partialTick) {
        FreelookModule module = freelookModule();
        if (module == null) {
            return entity.getViewXRot(partialTick);
        }
        return Math.clamp(entity.getViewXRot(partialTick) + module.getFreelookPitch(), -90f, 90f);
    }

    /**
     * Returns the freelook module while it is enabled and freelook is active.
     *
     * @return the active freelook module, or null when freelook is off
     */
    private FreelookModule freelookModule() {
        return ModuleRegistry.INSTANCE.getModule(FreelookModule.class).filter(Module::isEnabled).filter(FreelookModule::isFreelookActive).orElse(null);
    }
}

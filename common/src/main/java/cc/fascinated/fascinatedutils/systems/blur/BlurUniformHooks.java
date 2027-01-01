package cc.fascinated.fascinatedutils.systems.blur;

import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.blur.BlurModule;

/**
 * The menu blur radius written to the global settings uniform. The uniform writers only lay out the buffer and delegate
 * the radius here, so the Blur module's rule is written once for every game version.
 */
public class BlurUniformHooks {
    /**
     * Returns the blur radius the shaders receive as a float, so the blur can animate between whole-pixel radii.
     *
     * @param menuBlurRadius the vanilla integer menu blur radius
     * @return the Blur module's strength scaled by its progress when the module is enabled, otherwise the vanilla radius as a float
     */
    public float floatBlurRadius(int menuBlurRadius) {
        BlurModule module = ModuleRegistry.INSTANCE.getModule(BlurModule.class).orElse(null);
        return (module != null && module.isEnabled()) ? module.getBlurStrength().getValue().floatValue() * module.getProgress() : (float) menuBlurRadius;
    }
}

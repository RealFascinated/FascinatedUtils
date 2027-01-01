package cc.fascinated.fascinatedutils.systems.modules.impl.fullbright;

import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;

/**
 * Reads the fullbright module's state for the lightmap hooks, which force the lightmap to a fixed brightness while the
 * module is enabled.
 */
public class FullbrightLighting {
    private static final float DISABLED = -1.0F;

    private float lastBrightness = DISABLED;

    /**
     * Returns whether the fullbright module is enabled.
     *
     * @return true while fullbright forces the lightmap to full brightness
     */
    public boolean isEnabled() {
        return ModuleRegistry.INSTANCE.isEnabled(FullbrightModule.class);
    }

    /**
     * Returns the brightness fullbright applies to the lightmap, or full brightness when the module is absent.
     *
     * @return the brightness from 0 to 1 that replaces the ambient light
     */
    public float brightness() {
        return ModuleRegistry.INSTANCE.getModule(FullbrightModule.class).map(module -> module.getBrightness().getValue().floatValue()).orElse(1.0F);
    }

    /**
     * Returns whether fullbright was toggled or its brightness changed since the last call.
     *
     * @return true when the lightmap needs an update to show the change
     */
    public boolean pollChange() {
        float currentBrightness = isEnabled() ? brightness() : DISABLED;
        boolean changed = currentBrightness != lastBrightness;
        lastBrightness = currentBrightness;
        return changed;
    }
}

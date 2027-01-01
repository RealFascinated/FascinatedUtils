package cc.fascinated.fascinatedutils.systems.blur;

import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.blur.BlurModule;
import net.minecraft.client.gui.screens.Screen;

/**
 * The screen background blur rules of the Blur module. The screen mixin only hooks the background draws and delegates
 * here, so the rules are written once for every game version.
 */
public class ScreenBlurHooks {
    /**
     * Reports that a screen drew a blurred background to the Blur module.
     *
     * @param screen the screen drawing its background
     */
    public void onBlurredBackground(Screen screen) {
        BlurModule module = activeModuleFor(screen);
        if (module != null) {
            module.onBlurDetected();
        }
    }

    /**
     * Reports that a screen drew a transparent background, and decides whether the blur must be applied before this
     * background's stratum. The blur is applied at most once per frame.
     *
     * @param screen the screen drawing its background
     * @return true when the caller must insert the blur before this stratum now
     */
    public boolean onTransparentBackground(Screen screen) {
        BlurModule module = activeModuleFor(screen);
        if (module == null) {
            return false;
        }
        module.onBlurDetected();
        if (!module.isBlurApplied() && Math.round(module.getBlurStrength().getValue().floatValue() * module.getProgress()) >= 1) {
            module.markBlurApplied();
            return true;
        }
        return false;
    }

    /**
     * Returns the Blur module when it is enabled and does not exclude the screen.
     *
     * @param screen the screen drawing its background
     * @return the Blur module, or null when blur does not apply to this screen
     */
    private BlurModule activeModuleFor(Screen screen) {
        BlurModule module = ModuleRegistry.INSTANCE.getModule(BlurModule.class).orElse(null);
        if (module == null || !module.isEnabled() || module.isDisabledScreen(screen.getClass().getName())) {
            return null;
        }
        return module;
    }
}

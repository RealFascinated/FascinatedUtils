package cc.fascinated.fascinatedutils.debug.integration.scene.impl.gui;

import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.client.runtime.AlumiteRuntime;
import cc.fascinated.fascinatedutils.debug.integration.scene.Scene;
import cc.fascinated.fascinatedutils.debug.integration.scene.SceneContext;
import cc.fascinated.fascinatedutils.gui.toast.Toast;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.vibrancy.VibrancyModule;

/**
 * Shows one toast of each kind the mod raises, stacked over the world, so the toast bar can be reviewed in one capture.
 */
public class ToastsScene extends Scene {
    public static final String ID = "screen.toasts";

    public ToastsScene() {
        super(ID, "Vibrancy and screenshot toasts stacked on screen together");
    }

    @Override
    public void setup(SceneContext context) {
        VibrancyModule vibrancy = ModuleRegistry.INSTANCE.getModule(VibrancyModule.class).orElseThrow();
        Toast.show(AlumiteRuntime.INSTANCE.getToastManager())
                .icon(vibrancy.getIcon().texture())
                .message(vibrancy.getTranslator().translate("alumite.module.vibrancy.disabled_shaders"))
                .send();
        Toast.show(AlumiteRuntime.INSTANCE.getToastManager())
                .icon(vibrancy.getIcon().texture())
                .message(vibrancy.getTranslator().translate("alumite.module.vibrancy.enabled_shaders"))
                .send();
        Toast.show(AlumiteRuntime.INSTANCE.getToastManager())
                .icon(ModUiTextures.COPY.texture())
                .message(vibrancy.getTranslator().translate("alumite.screenshot.copied"))
                .send();
    }
}

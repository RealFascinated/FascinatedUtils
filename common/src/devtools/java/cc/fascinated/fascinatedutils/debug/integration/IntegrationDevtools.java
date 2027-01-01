package cc.fascinated.fascinatedutils.debug.integration;

import cc.fascinated.fascinatedutils.client.runtime.DevtoolsEntrypoint;
import cc.fascinated.fascinatedutils.debug.integration.manifest.IntegrationManifest;
import cc.fascinated.fascinatedutils.debug.integration.run.world.IntegrationWorldScenario;
import cc.fascinated.fascinatedutils.debug.integration.scene.SceneRegistry;
import cc.fascinated.fascinatedutils.debug.integration.scene.impl.gui.ScreenScenes;
import cc.fascinated.fascinatedutils.event.FascinatedEventBus;
import cc.fascinated.fascinatedutils.event.impl.ClientTickEvent;
import cc.fascinated.fascinatedutils.platform.capability.PlatformCapabilities;
import cc.fascinated.fascinatedutils.platform.client.ClientAccess;
import cc.fascinated.fascinatedutils.platform.environment.BuildInfo;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.platform.gui.screen.GuiScreens;
import cc.fascinated.fascinatedutils.platform.gui.screen.ScreenContext;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.MixinEnvironment;

import java.io.IOException;
import java.nio.file.Path;

public class IntegrationDevtools implements DevtoolsEntrypoint {
    private IntegrationManifest manifest;

    /**
     * Wires the integration harness into the client once its services exist.
     *
     * @param buildInfo     the mod's build information
     * @param translator    the translator the screens use
     * @param screenContext the shared screen context
     * @param screens       the screen host
     * @param capabilities  the platform capabilities of this game version
     * @param dataDirectory the mod's data directory
     */
    @Override
    public void attach(BuildInfo buildInfo, Translator translator, ScreenContext screenContext, GuiScreens screens, PlatformCapabilities capabilities, Path dataDirectory) {
        if (System.getProperty("alumite.integration.manifest") != null) {
            manifest = new IntegrationManifest(translator, capabilities);
            FascinatedEventBus.INSTANCE.subscribe(this);
        } else if (System.getProperty("alumite.integration.scenario") != null) {
            MixinEnvironment.getCurrentEnvironment().audit();
            IntegrationOut.INSTANCE.printAndLog("mixin audit passed");
            ScreenScenes screenScenes = new ScreenScenes(buildInfo, translator, screenContext, screens);
            new IntegrationWorldScenario(new SceneRegistry(screenScenes)).register();
        }
    }

    @EventHandler
    private void writeManifest(ClientTickEvent event) {
        if (manifest == null || ClientAccess.hasOverlay() || !(GuiScreens.currentScreen() instanceof TitleScreen)) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        try {
            manifest.write(Path.of(System.getProperty("alumite.integration.manifest")));
            IntegrationOut.INSTANCE.done();
        } catch (IOException exception) {
            IntegrationOut.INSTANCE.printAndLog("FAILED manifest " + exception);
        } finally {
            manifest = null;
            minecraft.execute(minecraft::stop);
        }
    }
}

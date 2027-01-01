package cc.fascinated.fascinatedutils.client.runtime;

import cc.fascinated.fascinatedutils.platform.capability.PlatformCapabilities;
import cc.fascinated.fascinatedutils.platform.environment.BuildInfo;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.platform.gui.screen.ScreenContext;
import cc.fascinated.fascinatedutils.platform.gui.screen.GuiScreens;

import java.nio.file.Path;

/**
 * Fabric entrypoint that the devtools source set implements for dev runs. The release jar has no implementation, so the
 * client finds no entrypoint and nothing attaches.
 */
public interface DevtoolsEntrypoint {
    /**
     * The Fabric entrypoint key that the devtools mod declares its implementation under.
     */
    String ENTRYPOINT_KEY = "alumite-devtools";

    /**
     * Attaches the devtools once the client's services exist, on the client thread during initialization.
     *
     * @param buildInfo     the mod's build information
     * @param translator    the translator the screens use
     * @param screenContext the shared screen context
     * @param screens       the screen host
     * @param capabilities  the platform capabilities of this game version
     * @param dataDirectory the mod's data directory, where reports are saved
     */
    void attach(BuildInfo buildInfo, Translator translator, ScreenContext screenContext, GuiScreens screens, PlatformCapabilities capabilities, Path dataDirectory);
}

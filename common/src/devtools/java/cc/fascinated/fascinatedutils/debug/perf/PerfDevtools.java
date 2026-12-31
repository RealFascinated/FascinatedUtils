package cc.fascinated.fascinatedutils.debug.perf;

import cc.fascinated.fascinatedutils.client.runtime.DevtoolsEntrypoint;
import cc.fascinated.fascinatedutils.debug.perf.command.PerfCommand;
import cc.fascinated.fascinatedutils.debug.perf.core.PerfProbe;
import cc.fascinated.fascinatedutils.debug.perf.core.PerfRecorder;
import cc.fascinated.fascinatedutils.debug.perf.core.registry.PerfTestRegistry;
import cc.fascinated.fascinatedutils.debug.perf.manifest.PerfManifest;
import cc.fascinated.fascinatedutils.debug.perf.report.PerfReportStore;
import cc.fascinated.fascinatedutils.debug.perf.run.automation.PerfAutoRun;
import cc.fascinated.fascinatedutils.debug.perf.run.world.PerfWorldScenario;
import cc.fascinated.fascinatedutils.debug.perf.scene.PerfSceneRegistry;
import cc.fascinated.fascinatedutils.platform.capability.PlatformCapabilities;
import cc.fascinated.fascinatedutils.platform.environment.BuildInfo;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.platform.gui.screen.ScreenContext;
import cc.fascinated.fascinatedutils.platform.gui.screen.GuiScreens;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;

import java.nio.file.Path;

/**
 * Entrypoint of the perf harness in dev runs. Attaches the recorder to the release hooks and wires the suite, the
 * scenes, the tests and the {@code /perf} command.
 */
public class PerfDevtools implements DevtoolsEntrypoint {
    /**
     * Wires the perf harness into the client once its services exist.
     *
     * @param buildInfo     the mod's build information
     * @param translator    the translator the screens use
     * @param screenContext the shared screen context
     * @param screens       the screen host
     * @param capabilities  the platform capabilities of this game version
     * @param dataDirectory the mod's data directory, where reports are saved
     */
    @Override
    public void attach(BuildInfo buildInfo, Translator translator, ScreenContext screenContext, GuiScreens screens, PlatformCapabilities capabilities, Path dataDirectory) {
        PerfProbe.INSTANCE.attach(PerfRecorder.INSTANCE);
        new PerfManifest(translator, capabilities);
        new PerfReportStore(dataDirectory);
        new PerfTestRegistry(buildInfo, translator, screenContext, screens);
        new PerfSceneRegistry(buildInfo, translator, screenContext, screens);
        new PerfSuite(buildInfo);
        new PerfWorldScenario(buildInfo);
        PerfAutoRun.INSTANCE.register();
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> PerfCommand.register(dispatcher));
    }
}

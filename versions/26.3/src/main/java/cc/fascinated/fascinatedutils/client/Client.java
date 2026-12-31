package cc.fascinated.fascinatedutils.client;

import cc.fascinated.fascinatedutils.platform.input.MinecraftTextInput;
import cc.fascinated.fascinatedutils.platform.gui.screen.GuiScreens;
import cc.fascinated.fascinatedutils.platform.gui.ScreenContext;
import cc.fascinated.fascinatedutils.platform.gui.MinecraftWindowMetrics;
import cc.fascinated.fascinatedutils.gui.core.UiScale;
import java.nio.file.Path;
import java.nio.file.Paths;
import cc.fascinated.fascinatedutils.platform.environment.Desktop;
import cc.fascinated.fascinatedutils.platform.environment.MinecraftDesktop;
import cc.fascinated.fascinatedutils.platform.gui.TextLine;
import cc.fascinated.fascinatedutils.platform.gui.MinecraftTextLine;
import cc.fascinated.fascinatedutils.platform.gui.MinecraftGuiAssets;
import cc.fascinated.fascinatedutils.platform.chat.MinecraftChatDecorator;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.platform.gui.MinecraftTranslator;
import cc.fascinated.fascinatedutils.gui.screens.impl.ActionsOverlay;
import cc.fascinated.fascinatedutils.systems.settings.Settings;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.ModOrigin;
import net.fabricmc.loader.api.FabricLoader;
import cc.fascinated.fascinatedutils.platform.environment.ModInstall;
import cc.fascinated.fascinatedutils.platform.environment.BuildInfo;
import cc.fascinated.fascinatedutils.AlumiteMod;
import cc.fascinated.fascinatedutils.api.Alumite;
import cc.fascinated.fascinatedutils.debug.AlumiteDebugScreenEntry;
import cc.fascinated.fascinatedutils.client.keybind.KeybindsWrapper;
import cc.fascinated.fascinatedutils.platform.input.MinecraftInput;
import cc.fascinated.fascinatedutils.common.color.RainbowColors;
import cc.fascinated.fascinatedutils.debug.perf.command.PerfCommand;
import cc.fascinated.fascinatedutils.debug.perf.core.PerfProbe;
import cc.fascinated.fascinatedutils.debug.perf.core.PerfStartup;
import cc.fascinated.fascinatedutils.debug.perf.core.PerfTestRegistry;
import cc.fascinated.fascinatedutils.debug.perf.run.PerfAutoRun;
import cc.fascinated.fascinatedutils.debug.perf.run.PerfWorldScenario;
import cc.fascinated.fascinatedutils.event.FascinatedEventBus;
import cc.fascinated.fascinatedutils.event.impl.ClientTickEvent;
import cc.fascinated.fascinatedutils.event.impl.lifecycle.ClientStartedEvent;
import cc.fascinated.fascinatedutils.event.impl.lifecycle.ClientStoppingEvent;
import cc.fascinated.fascinatedutils.systems.hud.HudElementRegistrar;
import cc.fascinated.fascinatedutils.systems.hud.HudManager;
import cc.fascinated.fascinatedutils.renderer.world.FascinatedWorldRenderTypes;
import cc.fascinated.fascinatedutils.gui.render.AlumiteGuiRenderer;
import cc.fascinated.fascinatedutils.gui.core.overlay.UiOverlays;
import cc.fascinated.fascinatedutils.renderer.text.MinecraftTextService;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.blockoutline.BlockOutlineModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.itemtooltip.ItemTooltipModule;
import cc.fascinated.fascinatedutils.systems.screenshot.ScreenshotManager;
import cc.fascinated.fascinatedutils.systems.turboentities.TurboEntities;
import cc.fascinated.fascinatedutils.systems.turboparticles.TurboParticles;
import cc.fascinated.fascinatedutils.systems.waypoint.WaypointRepository;
import cc.fascinated.fascinatedutils.updater.Updater;
import cc.fascinated.fascinatedutils.debug.perf.scene.PerfSceneRegistry;
import cc.fascinated.fascinatedutils.debug.perf.report.PerfReportStore;
import cc.fascinated.fascinatedutils.debug.perf.PerfSuite;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.reloader.ResourceReloaderKeys;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.SharedConstants;
import lombok.extern.slf4j.Slf4j;

import java.util.Optional;

@Slf4j
public class Client implements ClientModInitializer {
    private static final PerfProbe.Section CLIENT_TICK_SECTION = PerfProbe.INSTANCE.section("client.tick");
    private static final Desktop DESKTOP = new MinecraftDesktop();

    /**
     * Resolves the game's screenshots folder, which the screenshot manager reads and the screens open.
     *
     * @return the screenshots folder inside the game directory
     */
    private static Path screenshotsDirectory() {
        return Paths.get(Minecraft.getInstance().gameDirectory.getAbsolutePath(), "screenshots");
    }

    /**
     * Runs the mod's end-of-client-tick work: keybind callbacks, then the {@link ClientTickEvent} post.
     *
     * @param client the Minecraft client
     */
    public static void dispatchEndClientTick(Minecraft client) {
        long tickStart = CLIENT_TICK_SECTION.begin();
        try {
            KeybindsWrapper.dispatchRegisteredCallbacks();
            FascinatedEventBus.INSTANCE.post(new ClientTickEvent(client));
        } finally {
            CLIENT_TICK_SECTION.end(tickStart);
        }
    }

    /**
     * Appends the Item Tooltip module's size lines through Fabric's tooltip event, after the base tooltip lines.
     */
    private static void registerItemTooltipCallback() {
        ItemTooltipCallback.EVENT.register((stack, tooltipContext, tooltipFlag, lines) -> {
            ModuleRegistry.INSTANCE.getModule(ItemTooltipModule.class).ifPresent(module -> {
                if (module.isEnabled()) {
                    for (TextLine line : module.itemSizeLines(stack)) {
                        lines.add(((MinecraftTextLine) line).getContents());
                    }
                }
            });
        });
    }

    /**
     * Refreshes GUI textures and clears cached text measurements on resource reload.
     */
    private static void registerGuiResourceReloadListener(MinecraftGuiAssets assets, MinecraftTextService textService) {
        ResourceLoader resourceLoader = ResourceLoader.get(PackType.CLIENT_RESOURCES);
        Identifier listenerId = Identifier.fromNamespaceAndPath(AlumiteMod.MOD_ID, "mini_message_width_cache");
        resourceLoader.registerReloadListener(listenerId, (sharedState, prepareExecutor, barrier, applyExecutor) -> barrier.wait(null).thenRunAsync(() -> {
            ModUiTextures.loadTextures(Minecraft.getInstance());
            assets.clearResolvedAssets();
            textService.clearCaches();
            AlumiteGuiRenderer.clearTextWidthCache();
        }, applyExecutor));
        resourceLoader.addListenerOrdering(ResourceReloaderKeys.Client.FONTS, listenerId);
        resourceLoader.addListenerOrdering(ResourceReloaderKeys.Client.LANGUAGES, listenerId);
    }

    @Override
    public void onInitializeClient() {
        PerfStartup.INSTANCE.markInitStart();
        AlumiteDebugScreenEntry.register();
        System.setProperty("java.awt.headless", "false");
        FabricLoader loader = FabricLoader.getInstance();
        Optional<ModContainer> modContainer = loader.getModContainer(BuildInfo.MOD_ID);
        BuildInfo buildInfo = new BuildInfo(
                modContainer.map(container -> container.getMetadata().getVersion().getFriendlyString()).orElse("?"),
                SharedConstants.getCurrentVersion().name(),
                loader.isDevelopmentEnvironment());
        ModInstall install = new ModInstall(loader.getGameDir(), loader.getConfigDir().resolve(BuildInfo.MOD_ID),
                modContainer.map(ModContainer::getOrigin)
                        .filter(origin -> origin.getKind() == ModOrigin.Kind.PATH)
                        .flatMap(origin -> origin.getPaths().stream().findFirst()));
        Translator translator = new MinecraftTranslator();
        MinecraftGuiAssets assets = new MinecraftGuiAssets();
        ModUiTextures.initialize(assets);
        MinecraftTextService textService = new MinecraftTextService();
        MinecraftInput input = new MinecraftInput();
        MinecraftTextInput textInput = new MinecraftTextInput();
        UiScale uiScale = new UiScale(new MinecraftWindowMetrics(), () -> Settings.INSTANCE.getHudScale().getValue().doubleValue());
        GuiScreens screens = new GuiScreens(uiScale, input, textService, textInput);
        ScreenContext screenContext = new ScreenContext(screens, uiScale, textInput,
                () -> DESKTOP.openFolder(screenshotsDirectory()));
        new UiOverlays(textService);
        new Settings(translator, KeybindsWrapper.INSTANCE, screenContext);
        new ActionsOverlay(screenContext, translator, input);
        Updater updater = new Updater(buildInfo, install, modContainer.isPresent());
        Alumite alumite = new Alumite(buildInfo, install.dataDirectory());

        FascinatedEventBus eventBus = FascinatedEventBus.INSTANCE;
        eventBus.ensureSetup();
        eventBus.subscribe(alumite);
        eventBus.subscribe(TurboParticles.INSTANCE);
        eventBus.subscribe(TurboEntities.INSTANCE);
        new PerfReportStore(install.dataDirectory());
        new PerfTestRegistry(buildInfo, translator, screenContext, screens);
        new PerfSceneRegistry(buildInfo, translator, screenContext, screens);
        new PerfSuite(buildInfo);
        new PerfWorldScenario(buildInfo);
        PerfAutoRun.INSTANCE.register();

        ClientLifecycleEvents.CLIENT_STARTED.register(client -> {
            eventBus.post(new ClientStartedEvent(client));
            try {
                ScreenshotManager.init(screenshotsDirectory());
            } catch (Throwable throwable) {
                log.error("Failed to initialise screenshot manager", throwable);
            }
        });
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            eventBus.post(new ClientStoppingEvent(client));
        });
        ClientTickEvents.END_CLIENT_TICK.register(Client::dispatchEndClientTick);
        registerGuiResourceReloadListener(assets, textService);
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            PerfCommand.register(dispatcher);
        });

        registerItemTooltipCallback();
        ModuleRegistry.INSTANCE.initialize(install.dataDirectory(), translator, new MinecraftChatDecorator(), KeybindsWrapper.INSTANCE,
                () -> MinecraftInput.isSprintPhysicallyHeld(Minecraft.getInstance()), assets, screenContext);
        new HudManager(screenContext, translator, buildInfo, updater::isHasUpdate).init();
        RainbowColors.init();
        FascinatedWorldRenderTypes.registerWithIris();
        LevelRenderEvents.BEFORE_BLOCK_OUTLINE.register(BlockOutlineModule::onBeforeBlockOutline);
        HudElementRegistrar.register();
        WaypointRepository.init(install.dataDirectory().resolve("waypoints.json"));

        // Starts the periodic update check; staged updates are applied on shutdown.
        updater.start();
        PerfStartup.INSTANCE.markInitEnd();
    }
}

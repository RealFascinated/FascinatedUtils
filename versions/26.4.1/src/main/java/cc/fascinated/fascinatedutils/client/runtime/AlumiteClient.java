package cc.fascinated.fascinatedutils.client.runtime;

import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.platform.input.text.MinecraftTextInput;
import cc.fascinated.fascinatedutils.platform.gui.screen.GuiScreens;
import cc.fascinated.fascinatedutils.platform.gui.screen.ScreenContext;
import cc.fascinated.fascinatedutils.platform.gui.screen.MinecraftWindowMetrics;
import cc.fascinated.fascinatedutils.gui.core.geometry.UiScale;
import cc.fascinated.fascinatedutils.gui.toast.ToastManager;
import cc.fascinated.fascinatedutils.systems.hud.element.HudModuleWidgetsElement;
import cc.fascinated.fascinatedutils.systems.modules.impl.waypoint.WaypointLabelHudElement;
import cc.fascinated.fascinatedutils.systems.turboweather.TurboWeather;
import java.nio.file.Path;
import java.nio.file.Paths;
import cc.fascinated.fascinatedutils.platform.Platform;
import cc.fascinated.fascinatedutils.platform.GameViews;
import cc.fascinated.fascinatedutils.platform.capability.MinecraftShaderPackStatus;
import cc.fascinated.fascinatedutils.platform.chat.MinecraftChatLog;
import cc.fascinated.fascinatedutils.platform.client.camera.MinecraftCameraControl;
import cc.fascinated.fascinatedutils.platform.client.view.MinecraftClientView;
import cc.fascinated.fascinatedutils.platform.client.thread.MinecraftMainThread;
import cc.fascinated.fascinatedutils.platform.client.player.MinecraftPlayerActions;
import cc.fascinated.fascinatedutils.platform.client.player.MinecraftPlayerView;
import cc.fascinated.fascinatedutils.platform.client.session.MinecraftSessionService;
import cc.fascinated.fascinatedutils.platform.client.sound.MinecraftSoundControl;
import cc.fascinated.fascinatedutils.platform.client.player.MinecraftPlayerInfoListener;
import cc.fascinated.fascinatedutils.platform.client.session.MinecraftWorldIdentity;
import cc.fascinated.fascinatedutils.platform.environment.resource.MinecraftResourceReload;
import cc.fascinated.fascinatedutils.platform.hud.view.MinecraftBossBarView;
import cc.fascinated.fascinatedutils.platform.hud.status.MinecraftEquipmentView;
import cc.fascinated.fascinatedutils.platform.hud.view.MinecraftSidebarView;
import cc.fascinated.fascinatedutils.platform.hud.status.MinecraftStatusEffectView;
import cc.fascinated.fascinatedutils.platform.hud.target.MinecraftTargetProbe;
import cc.fascinated.fascinatedutils.platform.hud.MinecraftTpsSampler;
import cc.fascinated.fascinatedutils.platform.capability.MinecraftPlatformCapabilities;
import cc.fascinated.fascinatedutils.platform.environment.desktop.MinecraftDesktop;
import cc.fascinated.fascinatedutils.platform.gui.asset.MinecraftAsset;
import cc.fascinated.fascinatedutils.platform.gui.text.TextLine;
import cc.fascinated.fascinatedutils.platform.gui.text.MinecraftTextLine;
import cc.fascinated.fascinatedutils.platform.gui.asset.MinecraftGuiAssets;
import cc.fascinated.fascinatedutils.platform.chat.MinecraftChatDecorator;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.platform.gui.text.MinecraftTranslator;
import cc.fascinated.fascinatedutils.gui.screens.impl.ActionsOverlay;
import cc.fascinated.fascinatedutils.systems.settings.Settings;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.ModOrigin;
import net.fabricmc.loader.api.FabricLoader;
import cc.fascinated.fascinatedutils.platform.environment.ModInstall;
import cc.fascinated.fascinatedutils.platform.environment.BuildInfo;
import cc.fascinated.fascinatedutils.api.Alumite;
import cc.fascinated.fascinatedutils.client.keybind.KeybindsWrapper;
import cc.fascinated.fascinatedutils.platform.input.binding.MinecraftInput;
import cc.fascinated.fascinatedutils.common.color.RainbowColors;
import cc.fascinated.fascinatedutils.debug.AlumiteDebugScreenEntry;
import cc.fascinated.fascinatedutils.debug.perf.core.PerfProbe;
import cc.fascinated.fascinatedutils.debug.perf.core.PerfStartup;
import cc.fascinated.fascinatedutils.event.FascinatedEventBus;
import cc.fascinated.fascinatedutils.event.impl.ClientTickEvent;
import cc.fascinated.fascinatedutils.event.impl.lifecycle.ClientStartedEvent;
import cc.fascinated.fascinatedutils.event.impl.lifecycle.ClientStoppingEvent;
import cc.fascinated.fascinatedutils.systems.events.InteractionEventRegistrar;
import cc.fascinated.fascinatedutils.systems.events.ScreenEventRegistrar;
import cc.fascinated.fascinatedutils.systems.events.WaypointEventRegistrar;
import cc.fascinated.fascinatedutils.systems.hud.element.HudElementRegistrar;
import cc.fascinated.fascinatedutils.systems.hud.HudManager;
import cc.fascinated.fascinatedutils.renderer.world.FascinatedWorldRenderTypes;
import cc.fascinated.fascinatedutils.gui.render.AlumiteGuiRenderer;
import cc.fascinated.fascinatedutils.gui.core.overlay.UiOverlays;
import cc.fascinated.fascinatedutils.platform.gui.texture.MinecraftUiTextureLoader;
import cc.fascinated.fascinatedutils.renderer.text.render.MinecraftTextService;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.blockoutline.BlockOutlineSubmitter;
import cc.fascinated.fascinatedutils.common.item.ItemStackSizeCalculator;
import cc.fascinated.fascinatedutils.systems.modules.impl.itemtooltip.ItemTooltipModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.mcutils.McUtilsModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.tps.TpsWidget;
import cc.fascinated.fascinatedutils.systems.modules.impl.wawla.extensions.WawlaExtensions;
import cc.fascinated.fascinatedutils.systems.screenshot.ScreenshotManager;
import cc.fascinated.fascinatedutils.systems.texture.MinecraftTextureSink;
import cc.fascinated.fascinatedutils.systems.texture.TextureManager;
import cc.fascinated.fascinatedutils.systems.turboentities.TurboEntities;
import cc.fascinated.fascinatedutils.systems.turboparticles.TurboParticles;
import cc.fascinated.fascinatedutils.systems.waypoint.WaypointRepository;
import cc.fascinated.fascinatedutils.updater.Updater;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.reloader.ResourceReloaderKeys;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.SharedConstants;
import net.minecraft.core.registries.BuiltInRegistries;
import lombok.extern.slf4j.Slf4j;

import java.util.Optional;

@Slf4j
public class AlumiteClient implements ClientModInitializer {
    private Settings settings;
    private HudManager hudManager;
    private static final PerfProbe.Section CLIENT_TICK_SECTION = PerfProbe.INSTANCE.section("client.tick");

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
     */
    public static void dispatchEndClientTick() {
        long tickStart = CLIENT_TICK_SECTION.begin();
        try {
            KeybindsWrapper.dispatchRegisteredCallbacks();
            FascinatedEventBus.INSTANCE.post(new ClientTickEvent());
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
                if (module.isEnabled() && module.getShowItemSize().isEnabled()) {
                    for (TextLine line : module.itemSizeLines(ItemStackSizeCalculator.INSTANCE.getStackSize(stack))) {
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
        Identifier listenerId = Identifier.fromNamespaceAndPath(BuildInfo.MOD_ID, "mini_message_width_cache");
        resourceLoader.registerReloadListener(listenerId, (sharedState, prepareExecutor, barrier, applyExecutor) -> barrier.wait(null).thenRunAsync(() -> {
            MinecraftUiTextureLoader.loadTextures(Minecraft.getInstance());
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
        MinecraftMainThread mainThread = new MinecraftMainThread();
        TextureManager textureManager = new TextureManager(new MinecraftTextureSink(assets), assets, mainThread);
        AlumiteDebugScreenEntry.register(textureManager);
        MinecraftTextService textService = new MinecraftTextService();
        Platform platform = new Platform(buildInfo, install, new MinecraftPlatformCapabilities(), translator,
                new MinecraftWindowMetrics(), KeybindsWrapper.INSTANCE, textService, assets, new MinecraftChatDecorator(),
                new MinecraftDesktop(), new MinecraftClientView(), new MinecraftPlayerView(), new MinecraftPlayerActions(),
                new MinecraftSessionService(), new MinecraftChatLog(), new MinecraftCameraControl(), new MinecraftSoundControl(),
                mainThread, new MinecraftWorldIdentity(), new MinecraftShaderPackStatus(), new MinecraftResourceReload());
        GameViews gameViews = new GameViews(new MinecraftSidebarView(), new MinecraftTargetProbe(new WawlaExtensions()), new MinecraftEquipmentView(),
                new MinecraftBossBarView(), new MinecraftStatusEffectView(),
                BuiltInRegistries.PARTICLE_TYPE.keySet().stream().map(MinecraftAsset::id).toList(),
                BuiltInRegistries.SOUND_EVENT.keySet().stream().map(MinecraftAsset::id).toList());
        MinecraftInput input = new MinecraftInput();
        MinecraftTextInput textInput = new MinecraftTextInput();
        UiScale uiScale = new UiScale(platform.window(), () -> settings.getHudScale().getValue().doubleValue());
        GuiScreens screens = new GuiScreens(uiScale, input, textService, textInput);
        UiOverlays uiOverlays = new UiOverlays(textService, uiScale);
        ToastManager toastManager = new ToastManager(uiOverlays);
        ScreenContext screenContext = new ScreenContext(screens, uiScale, textInput, textService,
                () -> platform.desktop().openFolder(screenshotsDirectory()), toastManager);
        // Settings and the HUD refer to each other: the HUD edit keybind toggles the HUD, which reads the seamless panels setting.
        settings = new Settings(translator, platform.capabilities(), KeybindsWrapper.INSTANCE, screenContext,
                () -> hudManager.setEditMode(!hudManager.isEditMode()));
        Updater updater = new Updater(buildInfo, install, modContainer.isPresent());
        Alumite alumite = new Alumite(buildInfo, install.dataDirectory(), platform.session());
        TurboEntities turboEntities = new TurboEntities(settings, platform.client(), platform.player());
        TurboParticles turboParticles = new TurboParticles(settings, platform.client(), platform.player());
        TurboWeather turboWeather = new TurboWeather(settings);
        WaypointRepository waypointRepository = new WaypointRepository(install.dataDirectory().resolve("waypoints.json"), platform.client(), platform.world());
        hudManager = new HudManager(screenContext, translator, buildInfo, updater::isHasUpdate, uiScale, uiOverlays, settings,
                name -> Profiler.get().push(name), () -> Profiler.get().pop());
        ActionsOverlay actionsOverlay = new ActionsOverlay(screenContext, translator, uiScale, uiOverlays, hudManager);
        HudModuleWidgetsElement hudModuleWidgets = new HudModuleWidgetsElement(hudManager, uiScale, textService);
        new AlumiteRuntime(uiScale, uiOverlays, settings, hudManager, hudModuleWidgets, actionsOverlay, alumite,
                waypointRepository, toastManager, turboEntities, turboParticles, turboWeather, textService, textureManager);
        WaypointLabelHudElement waypointLabels = new WaypointLabelHudElement(uiOverlays, uiScale, textService, waypointRepository);

        FascinatedEventBus eventBus = FascinatedEventBus.INSTANCE;
        eventBus.ensureSetup();
        eventBus.subscribe(alumite);
        eventBus.subscribe(turboParticles);
        eventBus.subscribe(turboEntities);
        FabricLoader.getInstance().getEntrypoints(DevtoolsEntrypoint.ENTRYPOINT_KEY, DevtoolsEntrypoint.class)
                .forEach(devtools -> devtools.attach(buildInfo, translator, screenContext, screens, platform.capabilities(), install.dataDirectory()));

        ClientLifecycleEvents.CLIENT_STARTED.register(client -> {
            eventBus.post(new ClientStartedEvent());
            try {
                ScreenshotManager.init(screenshotsDirectory(), textureManager);
            } catch (Throwable throwable) {
                log.error("Failed to initialise screenshot manager", throwable);
            }
        });
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            eventBus.post(new ClientStoppingEvent());
        });
        ClientTickEvents.END_CLIENT_TICK.register(minecraftClient -> dispatchEndClientTick());
        registerGuiResourceReloadListener(assets, textService);

        registerItemTooltipCallback();
        ModuleRegistry.INSTANCE.initialize(install.dataDirectory(), platform, gameViews,
                () -> MinecraftInput.isSprintPhysicallyHeld(Minecraft.getInstance()), screenContext, settings, uiScale, waypointRepository);
        // Platform listeners read game state and feed the modules, which hold only core values.
        ModuleRegistry.INSTANCE.getModule(TpsWidget.class).ifPresent(tpsWidget -> eventBus.subscribe(new MinecraftTpsSampler(tpsWidget)));
        ModuleRegistry.INSTANCE.getModule(McUtilsModule.class).ifPresent(mcUtilsModule -> eventBus.subscribe(new MinecraftPlayerInfoListener(mcUtilsModule)));
        hudManager.init();
        RainbowColors.init();
        FascinatedWorldRenderTypes.registerWithIris();
        LevelRenderEvents.BEFORE_BLOCK_OUTLINE.register(BlockOutlineSubmitter::onBeforeBlockOutline);
        HudElementRegistrar.register(hudModuleWidgets, waypointLabels);
        new ScreenEventRegistrar(textService, input, uiScale).register();
        new InteractionEventRegistrar().register();
        new WaypointEventRegistrar().register();

        // Starts the periodic update check; staged updates are applied on shutdown.
        updater.start();
        PerfStartup.INSTANCE.markInitEnd();
    }
}

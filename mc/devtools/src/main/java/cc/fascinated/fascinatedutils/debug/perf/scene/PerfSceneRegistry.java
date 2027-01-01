package cc.fascinated.fascinatedutils.debug.perf.scene;

import cc.fascinated.fascinatedutils.platform.client.player.MinecraftPlayerView;
import cc.fascinated.fascinatedutils.platform.client.player.MinecraftPlayerActions;
import cc.fascinated.fascinatedutils.client.runtime.AlumiteRuntime;
import cc.fascinated.fascinatedutils.platform.gui.screen.GuiScreens;
import cc.fascinated.fascinatedutils.platform.gui.screen.ScreenContext;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.debug.perf.coverage.PerfCoverage;
import cc.fascinated.fascinatedutils.debug.perf.scene.impl.gui.BigScoreboardPerfScene;
import cc.fascinated.fascinatedutils.debug.perf.scene.impl.camera.CameraPerfScene;
import cc.fascinated.fascinatedutils.debug.perf.scene.impl.network.ChatFloodPerfScene;
import cc.fascinated.fascinatedutils.debug.perf.scene.impl.entity.EntitiesPerfScene;
import cc.fascinated.fascinatedutils.debug.perf.scene.impl.camera.FlythroughPerfScene;
import cc.fascinated.fascinatedutils.debug.perf.scene.impl.entity.HeavyLoadPerfScene;
import cc.fascinated.fascinatedutils.debug.perf.scene.impl.entity.WorstCasePerfScene;
import cc.fascinated.fascinatedutils.debug.perf.scene.impl.turbo.TurboOffPerfScene;
import cc.fascinated.fascinatedutils.debug.perf.scene.impl.turbo.TurboWorldPerfScene;
import cc.fascinated.fascinatedutils.debug.perf.scene.impl.gui.HudOverlaysPerfScene;
import cc.fascinated.fascinatedutils.debug.perf.scene.impl.entity.IdlePerfScene;
import cc.fascinated.fascinatedutils.debug.perf.scene.impl.gui.InteractPerfScene;
import cc.fascinated.fascinatedutils.debug.perf.scene.impl.gui.InventoryPerfScene;
import cc.fascinated.fascinatedutils.debug.perf.scene.impl.gui.KeybindsPerfScene;
import cc.fascinated.fascinatedutils.debug.perf.scene.impl.network.PacketFloodPerfScene;
import cc.fascinated.fascinatedutils.debug.perf.scene.impl.environment.ParticlesPerfScene;
import cc.fascinated.fascinatedutils.debug.perf.scene.impl.gui.ScreenPerfScene;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.debug.perf.scene.impl.environment.SoundsPerfScene;
import cc.fascinated.fascinatedutils.debug.perf.scene.impl.environment.WaterPerfScene;
import cc.fascinated.fascinatedutils.gui.screens.impl.hudeditor.HudEditorScreen;
import cc.fascinated.fascinatedutils.gui.screens.impl.screenshot.ScreenshotScreen;
import cc.fascinated.fascinatedutils.gui.screens.impl.settings.ModSettingsScreen;
import cc.fascinated.fascinatedutils.gui.screens.impl.waypoint.CreateEditWaypointScreen;
import cc.fascinated.fascinatedutils.gui.screens.impl.waypoint.WaypointsScreen;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleId;
import cc.fascinated.fascinatedutils.platform.environment.BuildInfo;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Holds every {@link PerfScene} and every named {@link PerfScenario} preset. To add a scene, write the class and add
 * one {@code register(...)} line in {@link #initialize()}; to add a preset, add one {@code registerScenario(...)} line.
 */
public class PerfSceneRegistry {
    public static PerfSceneRegistry INSTANCE;

    private final BuildInfo buildInfo;

    private final Translator translator;
    private final ScreenContext screenContext;
    private final GuiScreens guiScreens;

    public PerfSceneRegistry(BuildInfo buildInfo, Translator translator, ScreenContext screenContext, GuiScreens guiScreens) {
        this.translator = translator;
        this.screenContext = screenContext;
        this.guiScreens = guiScreens;
        this.buildInfo = buildInfo;
        INSTANCE = this;
    }
    public static final String DEFAULT_SCENARIO = "default";

    private static final String DEFAULT_WORLD_NAME = "alumite_perf";
    private static final long DEFAULT_SEED = 7_340_193L;
    private static final int STANDARD_SETTLE_TICKS = 5 * PerfScenario.TICKS_PER_SECOND;
    private static final int STANDARD_MEASURE_TICKS = 10 * PerfScenario.TICKS_PER_SECOND;
    private static final int QUICK_SETTLE_TICKS = 2 * PerfScenario.TICKS_PER_SECOND;
    private static final int QUICK_MEASURE_TICKS = 3 * PerfScenario.TICKS_PER_SECOND;
    private static final int SHOT_SETTLE_TICKS = 3 * PerfScenario.TICKS_PER_SECOND;
    private static final int GUI_MEASURE_TICKS = 5 * PerfScenario.TICKS_PER_SECOND;

    private final Map<String, PerfScene> scenes = new LinkedHashMap<>();
    private final Map<String, PerfScenario> scenarios = new LinkedHashMap<>();
    private boolean initialized;

    /**
     * Registers every built-in scene and scenario. Runs once, after modules have been loaded.
     */
    public synchronized void initialize() {
        if (initialized) {
            return;
        }
        initialized = true;

        register(new IdlePerfScene());
        register(new EntitiesPerfScene(EntitiesPerfScene.ID, EntitiesPerfScene.GRID_SIZE));
        register(new TurboWorldPerfScene(TurboWorldPerfScene.RAIN, "Rain over the default terrain, to time weather extraction"));
        register(new TurboWorldPerfScene(TurboWorldPerfScene.DISPLAYS, "75 block, text and item displays at 50 to 60 blocks"));
        register(new TurboWorldPerfScene(TurboWorldPerfScene.NAMETAGS, "100 named sheep at 20 to 32 blocks, behind a wall at 16 blocks"));
        register(new ParticlesPerfScene());
        register(new HudOverlaysPerfScene());
        register(new CameraPerfScene());
        register(new InteractPerfScene());
        register(new WaterPerfScene());
        register(new SoundsPerfScene());
        register(new KeybindsPerfScene());
        register(new InventoryPerfScene());
        register(new EntitiesPerfScene("entities_x4", EntitiesPerfScene.GRID_SIZE * 2));
        register(new EntitiesPerfScene("entities_x9", EntitiesPerfScene.GRID_SIZE * 3));
        register(new FlythroughPerfScene());
        register(new ChatFloodPerfScene());
        register(new PacketFloodPerfScene());
        register(new BigScoreboardPerfScene());
        register(new WorstCasePerfScene());
        register(new HeavyLoadPerfScene());
        register(new TurboOffPerfScene(new EntitiesPerfScene("entities_x9", EntitiesPerfScene.GRID_SIZE * 3)));
        register(new TurboOffPerfScene(new TurboWorldPerfScene(TurboWorldPerfScene.NAMETAGS, "100 named sheep at 20 to 32 blocks, behind a wall at 16 blocks")));
        register(new TurboOffPerfScene(new TurboWorldPerfScene(TurboWorldPerfScene.DISPLAYS, "75 block, text and item displays at 50 to 60 blocks")));
        register(new TurboOffPerfScene(new TurboWorldPerfScene(TurboWorldPerfScene.RAIN, "Rain over the default terrain, to time weather extraction")));
        register(new TurboOffPerfScene(new ParticlesPerfScene()));
        register(new TurboOffPerfScene(new WorstCasePerfScene()));
        register(new ScreenPerfScene("pause", "Vanilla pause menu with the mod's buttons and actions overlay", () -> new PauseScreen(true), List.of(PerfCoverage.mixin("PauseScreenMixin"))));
        register(new ScreenPerfScene("settings", "Mod settings screen", () -> guiScreens.hostStandalone(new ModSettingsScreen(screenContext, translator, buildInfo, null, AlumiteRuntime.INSTANCE.getHudManager(), AlumiteRuntime.INSTANCE.getSettings())), List.of(PerfCoverage.screen(ModSettingsScreen.class), PerfCoverage.gui("node"), PerfCoverage.gui("layout"), PerfCoverage.gui("core"), PerfCoverage.common("setting"), PerfCoverage.common("util"))));
        register(new ScreenPerfScene("settings_detail", "Module settings page", () -> {
            ModSettingsScreen.rememberTab(ModSettingsScreen.TAB_MODULES);
            return guiScreens.hostStandalone(new ModSettingsScreen(screenContext, translator, buildInfo, ModuleRegistry.INSTANCE.getModules().stream().filter(module -> module.getDisplayName().equals("Armor HUD")).findFirst().orElse(null), AlumiteRuntime.INSTANCE.getHudManager(), AlumiteRuntime.INSTANCE.getSettings()));
        }, List.of(PerfCoverage.screen(ModSettingsScreen.class))));
        register(new ScreenPerfScene("settings_profiles", "Profiles tab", () -> {
            ModSettingsScreen.rememberTab(ModSettingsScreen.TAB_PROFILES);
            return guiScreens.hostStandalone(new ModSettingsScreen(screenContext, translator, buildInfo, null, AlumiteRuntime.INSTANCE.getHudManager(), AlumiteRuntime.INSTANCE.getSettings()));
        }, List.of(PerfCoverage.screen(ModSettingsScreen.class))));
        register(new ScreenPerfScene("settings_global", "Global settings tab", () -> {
            ModSettingsScreen.rememberTab(ModSettingsScreen.TAB_SETTINGS);
            return guiScreens.hostStandalone(new ModSettingsScreen(screenContext, translator, buildInfo, null, AlumiteRuntime.INSTANCE.getHudManager(), AlumiteRuntime.INSTANCE.getSettings()));
        }, List.of(PerfCoverage.screen(ModSettingsScreen.class))));
        register(new ScreenPerfScene("hud_editor", "HUD editor with every panel", () -> {
            AlumiteRuntime.INSTANCE.getHudManager().markEditModeActive();
            return guiScreens.hostStandalone(AlumiteRuntime.INSTANCE.getHudManager().createEditorScreen());
        }, () -> AlumiteRuntime.INSTANCE.getHudManager().clearEditModeAfterEditorRemoved(), List.of(PerfCoverage.screen(HudEditorScreen.class), PerfCoverage.gui("anim"), PerfCoverage.mixin("gui.GuiSpriteBlitInvoker"))));
        register(new ScreenPerfScene("screenshots", "Screenshot gallery", () -> guiScreens.hostStandalone(new ScreenshotScreen(screenContext, translator)), List.of(PerfCoverage.screen(ScreenshotScreen.class), PerfCoverage.system("screenshot"), PerfCoverage.system("texture"))));
        register(new ScreenPerfScene("chat", "Chat screen with the chat search box open", () -> new ChatScreen("", false), List.of(PerfCoverage.mixin("chat.ChatScreenMixin"), PerfCoverage.module(ModuleId.CHAT))));
        register(new ScreenPerfScene("waypoints", "Waypoint list", () -> guiScreens.hostStandalone(new WaypointsScreen(screenContext, translator, AlumiteRuntime.INSTANCE.getWaypointRepository(), new MinecraftPlayerView(), new MinecraftPlayerActions())), List.of(PerfCoverage.screen(WaypointsScreen.class), PerfCoverage.system("waypoint"), PerfCoverage.gui("components"))));
        register(new ScreenPerfScene("waypoint_edit", "Create waypoint form", () -> guiScreens.hostStandalone(new CreateEditWaypointScreen(screenContext, translator, AlumiteRuntime.INSTANCE.getWaypointRepository(), new MinecraftPlayerView(), CreateEditWaypointScreen.Type.CREATE, null)), List.of(PerfCoverage.screen(CreateEditWaypointScreen.class))));
        register(new ScreenPerfScene("select_world", "Vanilla world list with world sizes", () -> new SelectWorldScreen(new TitleScreen()), List.of(PerfCoverage.mixin("worldsize.WorldListEntryMixin"), PerfCoverage.mixin("worldsize.WorldSelectionListMixin"), PerfCoverage.module(ModuleId.WORLD_SIZE))));
        register(new ScreenPerfScene("title", "Vanilla title screen with the mod's additions", TitleScreen::new, List.of()));

        List<String> allScenes = new ArrayList<>(scenes.keySet());
        List<String> screenScenes = allScenes.stream().filter(sceneId -> sceneId.startsWith(ScreenPerfScene.ID_PREFIX) || sceneId.equals(InventoryPerfScene.ID)).toList();
        registerScenario(new PerfScenario(DEFAULT_SCENARIO, DEFAULT_WORLD_NAME, DEFAULT_SEED, PerfScenario.WorldType.NORMAL, STANDARD_SETTLE_TICKS, STANDARD_MEASURE_TICKS, PerfScenario.ModuleMode.ALL, List.of(IdlePerfScene.ID, EntitiesPerfScene.ID, ParticlesPerfScene.ID, HudOverlaysPerfScene.ID, CameraPerfScene.ID), false));
        registerScenario(new PerfScenario("quick", DEFAULT_WORLD_NAME, DEFAULT_SEED, PerfScenario.WorldType.NORMAL, QUICK_SETTLE_TICKS, QUICK_MEASURE_TICKS, PerfScenario.ModuleMode.ALL, List.of(IdlePerfScene.ID, EntitiesPerfScene.ID, ParticlesPerfScene.ID), false));
        registerScenario(new PerfScenario("gui", DEFAULT_WORLD_NAME, DEFAULT_SEED, PerfScenario.WorldType.NORMAL, QUICK_SETTLE_TICKS, GUI_MEASURE_TICKS, PerfScenario.ModuleMode.ALL, screenScenes, false));
        List<String> shotScenes = new ArrayList<>(List.of(IdlePerfScene.ID, HudOverlaysPerfScene.ID));
        shotScenes.addAll(screenScenes);
        registerScenario(new PerfScenario("shots", DEFAULT_WORLD_NAME, DEFAULT_SEED, PerfScenario.WorldType.NORMAL, SHOT_SETTLE_TICKS, QUICK_MEASURE_TICKS, PerfScenario.ModuleMode.ALL, shotScenes, false));
        registerScenario(new PerfScenario("full", DEFAULT_WORLD_NAME, DEFAULT_SEED, PerfScenario.WorldType.NORMAL, STANDARD_SETTLE_TICKS, STANDARD_MEASURE_TICKS, PerfScenario.ModuleMode.ALL, allScenes, true));
    }

    /**
     * Adds a scene. Its id must be unique.
     *
     * @param scene the scene to add
     */
    public void register(PerfScene scene) {
        if (scenes.putIfAbsent(scene.getId(), scene) != null) {
            throw new IllegalArgumentException("Duplicate perf scene " + scene.getId());
        }
    }

    /**
     * Adds a scenario preset, selectable with {@code -Dalumite.perf.scenario=<name>}.
     *
     * @param scenario the preset to add
     */
    public void registerScenario(PerfScenario scenario) {
        scenarios.put(scenario.name(), scenario);
    }

    /**
     * Lists every registered scene in run order.
     *
     * @return an unmodifiable list of scenes
     */
    public List<PerfScene> getScenes() {
        initialize();
        return Collections.unmodifiableList(new ArrayList<>(scenes.values()));
    }

    /**
     * Looks up a scene by id.
     *
     * @param sceneId the scene id
     * @return the scene, or empty when no scene has that id
     */
    public Optional<PerfScene> getScene(String sceneId) {
        initialize();
        return Optional.ofNullable(scenes.get(sceneId));
    }

    /**
     * Looks up a scenario preset by name.
     *
     * @param name the preset name
     * @return the preset, or empty when none has that name
     */
    public Optional<PerfScenario> getScenario(String name) {
        initialize();
        return Optional.ofNullable(scenarios.get(name));
    }

    /**
     * Lists the preset names.
     *
     * @return the names in registration order
     */
    public List<String> getScenarioNames() {
        initialize();
        return List.copyOf(scenarios.keySet());
    }
}

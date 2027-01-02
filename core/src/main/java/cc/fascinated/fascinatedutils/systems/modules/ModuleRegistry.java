package cc.fascinated.fascinatedutils.systems.modules;

import cc.fascinated.fascinatedutils.platform.gui.screen.ScreenContext;
import cc.fascinated.fascinatedutils.platform.input.binding.Keybinds;
import cc.fascinated.fascinatedutils.platform.GameViews;
import cc.fascinated.fascinatedutils.platform.Platform;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.platform.gui.asset.GuiAssets;
import cc.fascinated.fascinatedutils.event.FascinatedEventBus;
import cc.fascinated.fascinatedutils.systems.config.ModConfig;
import cc.fascinated.fascinatedutils.gui.core.geometry.UiScale;
import cc.fascinated.fascinatedutils.systems.settings.Settings;
import cc.fascinated.fascinatedutils.systems.waypoint.WaypointRepository;
import cc.fascinated.fascinatedutils.systems.hud.HudHostModule;
import cc.fascinated.fascinatedutils.systems.hud.panel.HudPanel;
import cc.fascinated.fascinatedutils.systems.modules.impl.armor.ArmorModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.blockoutline.BlockOutlineModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.blur.BlurModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.bossbar.BossbarModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.chat.ChatModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.clock.ClockWidget;
import cc.fascinated.fascinatedutils.systems.modules.impl.containerpreview.ContainerPreviewModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.coordinates.CoordinatesWidget;
import cc.fascinated.fascinatedutils.systems.modules.impl.cps.CpsWidget;
import cc.fascinated.fascinatedutils.systems.modules.impl.days.DaysCounterWidget;
import cc.fascinated.fascinatedutils.systems.modules.impl.fogcustomizer.FogCustomizerModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.fps.FpsWidget;
import cc.fascinated.fascinatedutils.systems.modules.impl.freelook.FreelookModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.fullbright.FullbrightModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.hurtcam.HurtcamModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.hypixel.HypixelModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.inventorytweaks.InventoryTweaksModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.itemtooltip.ItemTooltipModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.memory.MemoryWidget;
import cc.fascinated.fascinatedutils.systems.modules.impl.movement.MovementModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.music.MusicModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.particlefilter.ParticleFilterModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.ping.PingWidget;
import cc.fascinated.fascinatedutils.systems.modules.impl.reach.ReachWidget;
import cc.fascinated.fascinatedutils.systems.modules.impl.scoreboard.ScoreboardModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.soundfilter.SoundFilterModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.speed.SpeedWidget;
import cc.fascinated.fascinatedutils.systems.modules.impl.statuseffects.StatusEffectsModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.systemcpu.SystemCpuUsageWidget;
import cc.fascinated.fascinatedutils.systems.modules.impl.tab.TabModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.translation.TranslationModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.timechanger.TimeChangerModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.titles.TitlesModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.tps.TpsWidget;
import cc.fascinated.fascinatedutils.systems.modules.impl.vibrancy.VibrancyModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.wawla.WawlaWidget;
import cc.fascinated.fascinatedutils.systems.modules.impl.waypoint.WaypointsModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.worldsize.WorldSizeModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.zoom.ZoomModule;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.Set;
import java.nio.file.Path;

@Getter
@Slf4j
public class ModuleRegistry {
    public static final ModuleRegistry INSTANCE = new ModuleRegistry();
    private final List<Module> modules = new ArrayList<>();
    @Getter(AccessLevel.NONE)
    // Holds one Optional per module so per-frame lookups allocate nothing.
    private final Map<Class<?>, Optional<Module>> modulesByClass = new HashMap<>();
    private boolean initialized;

    private ModuleRegistry() {
        FascinatedEventBus.INSTANCE.subscribe(this);
    }

    /**
     * Registers built-in modules, loads persisted config, and registers the end-of-tick hook.
     *
     * @param dataDirectory the directory for persisted mod data
     * @param translator the active translations for all modules
     * @param chatDecorator applies native styling to chat messages
     * @param keybinds the platform keybind registry
     * @param sprintHeld checks whether the vanilla sprint input is physically held
     * @param assets resolves GUI asset handles for the modules
     */
    public void initialize(Path dataDirectory, Platform platform, GameViews gameViews, BooleanSupplier sprintHeld, ScreenContext screenContext,
                           Settings settings, UiScale uiScale, WaypointRepository waypointRepository) {
        if (initialized) {
            return;
        }
        Translator translator = platform.translator();
        GuiAssets assets = platform.assets();
        Keybinds keybinds = platform.keybinds();

        modules.add(new ScoreboardModule(translator, gameViews.sidebar(), platform.text()));
        modules.add(new StatusEffectsModule(translator, assets, gameViews.statusEffects(), platform.text()));
        modules.add(new MovementModule(translator, sprintHeld, platform.player(), platform.playerActions(), platform.text()));
        modules.add(new TitlesModule(translator));
        modules.add(new ChatModule(translator, dataDirectory, platform.chatDecorator(), platform.chatLog(), platform.session(), platform.client(), settings));
        modules.add(new TranslationModule(translator, platform.chatLog(), platform.chatDecorator(), platform.client()));
        modules.add(new ZoomModule(translator, keybinds, platform.client()));
        modules.add(new FreelookModule(translator, keybinds, platform.camera()));
        modules.add(new TabModule(translator, platform.text()));
        modules.add(new VibrancyModule(translator, platform.shaders(), platform.resources(), screenContext.toasts()));
        modules.add(new BlurModule(translator));
        modules.add(new HurtcamModule(translator));
        modules.add(new BossbarModule(translator, assets, gameViews.bossBars(), platform.text()));
        modules.add(new InventoryTweaksModule(translator));
        modules.add(new HypixelModule(translator, platform.client(), platform.mainThread(), platform.playerActions()));
        modules.add(new FogCustomizerModule(translator));
        modules.add(new FpsWidget(translator, platform.text()));
        modules.add(new CpsWidget(translator, platform.client(), platform.text()));
        modules.add(new TpsWidget(translator, platform.text()));
        modules.add(new SystemCpuUsageWidget(translator, platform.text()));
        modules.add(new ClockWidget(translator, settings, platform.text()));
        modules.add(new DaysCounterWidget(translator, platform.client(), platform.player(), platform.text()));
        modules.add(new MemoryWidget(translator, platform.text()));
        modules.add(new CoordinatesWidget(translator, platform.player(), platform.text()));
        modules.add(new PingWidget(translator, platform.client(), platform.text()));
        modules.add(new ArmorModule(translator, gameViews.equipment(), platform.text()));
        modules.add(new WawlaWidget(translator, gameViews.targetProbe(), platform.text()));
        modules.add(new TimeChangerModule(translator, settings));
        modules.add(new BlockOutlineModule(translator));
        modules.add(new SoundFilterModule(translator, gameViews.soundIds()));
        modules.add(new ParticleFilterModule(translator, gameViews.particleIds()));
        modules.add(new SpeedWidget(translator, platform.client(), platform.player(), platform.text()));
        modules.add(new ReachWidget(translator, platform.client(), platform.text()));
        modules.add(new FullbrightModule(translator));
        modules.add(new ItemTooltipModule(translator, platform.text()));
        modules.add(new ContainerPreviewModule(translator));
        modules.add(new WaypointsModule(translator, keybinds, screenContext, waypointRepository, platform.player(), platform.playerActions()));
        modules.add(new WorldSizeModule(translator, platform.install().gameDirectory().resolve("saves")));
        modules.add(new MusicModule(translator, platform.client(), platform.sounds()));

        Set<String> registeredModuleKeys = new HashSet<>();
        for (Module module : modules) {
            if (!registeredModuleKeys.add(module.getModuleKey())) {
                throw new IllegalStateException("Duplicate module id '" + module.getModuleKey() + "'");
            }
            FascinatedEventBus.INSTANCE.subscribe(module);
            modulesByClass.putIfAbsent(module.getClass(), Optional.of(module));

            log.info("Loaded module {} with {} settings", module.getDisplayName(), module.getAllSettings().size());
        }

        new ModConfig(dataDirectory, settings);
        ModConfig.profiles().loadActiveProfile();
        ModConfig.config().load();

        initialized = true;
    }

    /**
     * Lists every registered module.
     *
     * @return an unmodifiable list of modules
     */
    public List<Module> getModules() {
        return Collections.unmodifiableList(modules);
    }

    public List<HudPanel> getHudPanels() {
        List<HudPanel> hudPanels = new ArrayList<>();
        for (Module module : modules) {
            if (module instanceof HudHostModule hudHost) {
                hudPanels.addAll(hudHost.registeredHudPanels());
            }
        }
        return Collections.unmodifiableList(hudPanels);
    }

    /**
     * Resolves a module by its concrete class.
     *
     * @param moduleClass the module implementation class
     * @param <T>         module type
     * @return the registered module instance, or an empty optional when none match
     */
    public <T extends Module> Optional<T> getModule(Class<T> moduleClass) {
        @SuppressWarnings("unchecked")
        Optional<T> module = (Optional<T>) modulesByClass.getOrDefault(moduleClass, Optional.empty());
        return module;
    }

    /**
     * Checks whether a module is registered and currently enabled.
     *
     * @param moduleClass the module implementation class
     * @return true when the module exists and is enabled
     */
    public boolean isEnabled(Class<? extends Module> moduleClass) {
        Optional<? extends Module> module = getModule(moduleClass);
        return module.isPresent() && module.get().isEnabled();
    }
}

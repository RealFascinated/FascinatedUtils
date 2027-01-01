package cc.fascinated.fascinatedutils.systems.settings;

import cc.fascinated.fascinatedutils.platform.capability.Capability;
import cc.fascinated.fascinatedutils.platform.capability.PlatformCapabilities;
import cc.fascinated.fascinatedutils.platform.gui.screen.ScreenContext;
import cc.fascinated.fascinatedutils.platform.input.binding.Keybinds;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.common.setting.Setting;
import cc.fascinated.fascinatedutils.common.setting.impl.BooleanSetting;
import cc.fascinated.fascinatedutils.common.setting.impl.EnumSetting;
import cc.fascinated.fascinatedutils.common.setting.impl.KeybindSetting;
import cc.fascinated.fascinatedutils.common.setting.impl.SliderSetting;
import cc.fascinated.fascinatedutils.gui.screens.impl.screenshot.ScreenshotScreen;
import cc.fascinated.fascinatedutils.gui.screens.impl.settings.state.ModuleSort;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Getter
public class Settings {
    private final Translator translator;
    private final PlatformCapabilities capabilities;

    /** Whether the OS is macOS, read from the JVM so core settings need no game platform type. */
    private static final boolean MAC_OS = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("mac");

    private static final String CATEGORY_GENERAL = "alumite.setting.category.general";
    private static final String CATEGORY_PERFORMANCE = "alumite.setting.category.performance";
    private static final String CATEGORY_TURBO_RENDERING = "alumite.setting.category.turbo_rendering";

    private final List<Setting<?>> settings = new ArrayList<>();

    private final KeybindSetting shellOpenKeybind;
    private final KeybindSetting screenshotsKeybind;

    private final BooleanSetting showSelfNameplate = BooleanSetting.builder().id("show_self_nameplate")
            .defaultValue(true)
            .categoryDisplayKey(CATEGORY_GENERAL)
            .build();

    private final BooleanSetting showServerListInPauseMenu = BooleanSetting.builder().id("show_server_list_in_pause_menu")
            .defaultValue(true)
            .categoryDisplayKey(CATEGORY_GENERAL)
            .build();

    private final BooleanSetting confirmDisconnect = BooleanSetting.builder().id("confirm_disconnect")
            .defaultValue(false)
            .categoryDisplayKey(CATEGORY_GENERAL)
            .build();

    private final BooleanSetting seamlessPanels = BooleanSetting.builder().id("seamless_panels")
            .defaultValue(true)
            .categoryDisplayKey(CATEGORY_GENERAL)
            .build();

    private final SliderSetting hudScale = SliderSetting.builder().id("hud_scale")
            .defaultValue(1f)
            .minValue(0.5f)
            .maxValue(3f)
            .step(0.1f)
            .categoryDisplayKey(CATEGORY_GENERAL)
            .build();

    private final EnumSetting<TimeFormat> timeFormat = EnumSetting.<TimeFormat>builder().id("time_format")
            .defaultValue(TimeFormat.TWENTY_FOUR_HOUR)
            .valueFormatter(format -> format.displayName(getTranslator()))
            .categoryDisplayKey(CATEGORY_GENERAL)
            .build();

    private final BooleanSetting reduceMacOSResolution = BooleanSetting.builder().id("reduce_mac_os_resolution")
            .defaultValue(false)
            .locked(() -> !MAC_OS)
            .lockedReason(() -> getTranslator().translate("alumite.setting.lock_reason.requires_mac_os"))
            .categoryDisplayKey(CATEGORY_PERFORMANCE)
            .build();

    private final BooleanSetting unfocusedFpsCap = BooleanSetting.builder().id("unfocused_fps_cap")
            .defaultValue(true)
            .categoryDisplayKey(CATEGORY_PERFORMANCE)
            .build();

    // The client runs at most 10 catch-up ticks per frame, so 20 TPS needs more than 2 FPS; 5 leaves room for slow frames.
    private final SliderSetting unfocusedFpsLimit = SliderSetting.builder().id("unfocused_fps_limit")
            .defaultValue(15f)
            .minValue(5f)
            .maxValue(60f)
            .step(5f)
            .valueFormatter(limit -> limit.intValue() + " FPS")
            .categoryDisplayKey(CATEGORY_PERFORMANCE)
            .build();

    private final BooleanSetting turboEntities = BooleanSetting.builder().id("turbo_entities")
            .defaultValue(true)
            .locked(() -> !isSupported(Capability.ENTITY_CULLING))
            .lockedReason(() -> unavailableReason(Capability.ENTITY_CULLING))
            .categoryDisplayKey(CATEGORY_TURBO_RENDERING)
            .build();

    private final BooleanSetting turboParticles = BooleanSetting.builder().id("turbo_particles")
            .defaultValue(true)
            .locked(() -> !isSupported(Capability.PARTICLE_CULLING))
            .lockedReason(() -> unavailableReason(Capability.PARTICLE_CULLING))
            .categoryDisplayKey(CATEGORY_TURBO_RENDERING)
            .build();

    private final EnumSetting<ModuleSort> moduleSort = EnumSetting.<ModuleSort>builder().id("module_sort")
            .defaultValue(ModuleSort.DEFAULT)
            .valueFormatter(sort -> sort.displayName(getTranslator()))
            .build();

    public Settings(Translator translator, PlatformCapabilities capabilities, Keybinds keybinds, ScreenContext screenContext, Runnable toggleHudEditMode) {
        this.translator = translator;
        this.capabilities = capabilities;
        shellOpenKeybind = new KeybindSetting("settings_keybind", keybinds.register(
                "key.alumite.settings_keybind",
                "key.keyboard.right.shift",
                toggleHudEditMode
        ));
        screenshotsKeybind = new KeybindSetting("screenshots_keybind", keybinds.register(
                "key.alumite.screenshots_keybind",
                "key.keyboard.u",
                () -> screenContext.screens().open(new ScreenshotScreen(screenContext, getTranslator()))
        ));
        addSetting(shellOpenKeybind);
        addSetting(screenshotsKeybind);
        addSetting(showSelfNameplate);
        addSetting(showServerListInPauseMenu);
        addSetting(confirmDisconnect);
        addSetting(seamlessPanels);
        addSetting(hudScale);
        addSetting(timeFormat);
        addSetting(reduceMacOSResolution);
        addSetting(unfocusedFpsCap);
        addSetting(unfocusedFpsLimit);
        unfocusedFpsCap.addSubSetting(unfocusedFpsLimit);
        addSetting(turboEntities);
        addSetting(turboParticles);
        addSetting(moduleSort);

        if (!MAC_OS && reduceMacOSResolution.isEnabled()) {
            reduceMacOSResolution.setValue(false);
        }
    }

    /**
     * Checks whether this platform provides a capability that a setting depends on.
     *
     * @param capability the capability the setting needs
     * @return whether the platform supports the capability
     */
    private boolean isSupported(Capability capability) {
        return capabilities.supports(capability);
    }

    /**
     * Translates why a capability is unavailable, for the greyed-out settings that need it.
     *
     * @param capability the capability the setting needs
     * @return the translated reason, or an empty string when the capability is supported
     */
    private String unavailableReason(Capability capability) {
        return capabilities.unavailableReason(capability).map(getTranslator()::translate).orElse("");
    }

    private void addSetting(Setting<?> setting) {
        setting.setTranslationKeyPrefix("alumite.setting");
        this.settings.add(setting);
    }
}

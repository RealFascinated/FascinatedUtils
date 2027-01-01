package cc.fascinated.fascinatedutils.gui.screens.impl.settings.tab;

import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.systems.modules.Module;
import cc.fascinated.fascinatedutils.systems.settings.Settings;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.function.BiFunction;

/**
 * The top-level tabs of the settings shell, in navigation rail order.
 */
@RequiredArgsConstructor
public enum SettingsTabType {
    MODULES("alumite.setting.shell.tab_modules", ModUiTextures.LAYOUT_GRID, (context, settings) -> {
        Module module = context.getState().openModule().get();
        return module != null ? new ModuleDetailTab(context, context.getTranslator(), module)
                : new ModuleGridTab(context, context.getTranslator(), settings);
    }),
    PROFILES("alumite.setting.shell.tab_profiles", ModUiTextures.USER_CIRCLE,
            (context, settings) -> new ProfilesTab(context, context.getTranslator())),
    SETTINGS("alumite.setting.shell.tab_settings", ModUiTextures.SETTINGS,
            (context, settings) -> new GlobalSettingsTab(context, context.getTranslator(), settings));

    @Getter
    private final String titleKey;
    @Getter
    private final ModUiTextures icon;
    private final BiFunction<SettingsTabContext, Settings, SettingsTab> factory;

    /**
     * Builds the page this tab currently shows.
     *
     * @param context what the pages of the shell share
     * @param settings the global settings
     * @return the page
     */
    public SettingsTab create(SettingsTabContext context, Settings settings) {
        return factory.apply(context, settings);
    }
}

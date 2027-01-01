package cc.fascinated.fascinatedutils.systems.modules.impl.clock;

import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.systems.settings.Settings;
import cc.fascinated.fascinatedutils.platform.gui.text.TextService;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.common.setting.impl.BooleanSetting;
import cc.fascinated.fascinatedutils.common.setting.impl.EnumSetting;
import cc.fascinated.fascinatedutils.systems.hud.appearance.HudDefaults;
import cc.fascinated.fascinatedutils.systems.hud.HudHostModule;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleId;
import cc.fascinated.fascinatedutils.systems.modules.impl.clock.hud.ClockHudPanel;
import lombok.AllArgsConstructor;
import lombok.Getter;

public class ClockWidget extends HudHostModule {

    private final EnumSetting<ClockFormat> clockFormat = EnumSetting.<ClockFormat>builder().id("clock_format").defaultValue(ClockFormat.DMY).valueFormatter(format -> format.displayName(getTranslator())).categoryDisplayKey(APPEARANCE_CATEGORY_DISPLAY_KEY).build();
    private final BooleanSetting showSeconds = BooleanSetting.builder().id("show_seconds").defaultValue(false).categoryDisplayKey(APPEARANCE_CATEGORY_DISPLAY_KEY).build();

    public ClockWidget(Translator translator, Settings settings, TextService textService) {
        super(translator, textService, ModuleId.CLOCK_WIDGET, ModUiTextures.CLOCK, HudDefaults.builder().build());
        addAppearanceSettings(true);
        addSetting(clockFormat);
        addSetting(showSeconds);
        registerHudPanel(new ClockHudPanel(this, textService, settings));
    }

    /**
     * Gets the setting that picks the date part shown by the clock.
     *
     * @return the clock format setting
     */
    public EnumSetting<ClockFormat> clockFormatSetting() {
        return clockFormat;
    }

    /**
     * Gets the setting that adds seconds to the time part shown by the clock.
     *
     * @return the show seconds setting
     */
    public BooleanSetting showSecondsSetting() {
        return showSeconds;
    }

    /**
     * The date part shown by the clock. The time part and its 12/24-hour notation come from the global time format.
     */
    @Getter
    @AllArgsConstructor
    public enum ClockFormat {
        DMY("dd MMM yyyy"), MDY("MMM dd, yyyy"), ISO("yyyy-MM-dd"), DMY_SHORT("dd/MM/yyyy"), TIME_ONLY("");

        /**
         * The date pattern, empty when only the time is shown.
         */
        private final String datePattern;

        /**
         * Resolves the label for this format.
         *
         * @param translator the active translations for the UI
         * @return the date pattern, or the translated "time only" label
         */
        public String displayName(Translator translator) {
            if (datePattern.isEmpty()) {
                return translator.translate("alumite.module.clockwidget.clock_format.time_only");
            }
            return datePattern;
        }
    }
}

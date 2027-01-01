package cc.fascinated.fascinatedutils.systems.modules.impl.fps;

import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.platform.gui.text.TextService;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.common.setting.impl.BooleanSetting;
import cc.fascinated.fascinatedutils.systems.hud.appearance.HudDefaults;
import cc.fascinated.fascinatedutils.systems.hud.HudHostModule;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleId;
import cc.fascinated.fascinatedutils.systems.modules.impl.fps.hud.FpsHudPanel;
import lombok.Getter;

@Getter
public class FpsWidget extends HudHostModule {

    private final BooleanSetting showOnePercentLows = BooleanSetting.builder().id("show_one_percent_lows").defaultValue(false).categoryDisplayKey(APPEARANCE_CATEGORY_DISPLAY_KEY).build();

    private final BooleanSetting showPointOnePercentLows = BooleanSetting.builder().id("show_point_one_percent_lows").defaultValue(false).categoryDisplayKey(APPEARANCE_CATEGORY_DISPLAY_KEY).build();


    public FpsWidget(Translator translator, TextService textService) {
        super(translator, textService, ModuleId.FPS_WIDGET, ModUiTextures.GAUGE, defaults());
        addAppearanceSettings(true);
        addSetting(showOnePercentLows);
        addSetting(showPointOnePercentLows);
        registerHudPanel(new FpsHudPanel(this, textService));
    }

    private static HudDefaults defaults() {
        return HudDefaults.builder().build();
    }
}

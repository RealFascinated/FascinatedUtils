package cc.fascinated.fascinatedutils.systems.modules.impl.cps;

import cc.fascinated.fascinatedutils.platform.gui.TextService;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.common.setting.impl.BooleanSetting;
import cc.fascinated.fascinatedutils.systems.hud.HudDefaults;
import cc.fascinated.fascinatedutils.systems.hud.HudHostModule;
import cc.fascinated.fascinatedutils.systems.modules.ModuleId;
import cc.fascinated.fascinatedutils.systems.modules.impl.cps.hud.CpsHudPanel;
import lombok.Getter;

@Getter
public class CpsWidget extends HudHostModule {
    private final BooleanSetting splitMouseButtons = BooleanSetting.builder().id("split_mouse_buttons")

            .defaultValue(false).categoryDisplayKey(APPEARANCE_CATEGORY_DISPLAY_KEY).build();


    public CpsWidget(Translator translator, TextService textService) {
        super(translator, textService, ModuleId.CPS_WIDGET, "cps", "CPS", HudDefaults.builder().build());
        addAppearanceSettings(true);
        addSetting(splitMouseButtons);
        registerHudPanel(new CpsHudPanel(this, textService));
        MouseClickRateTracker.INSTANCE.register();
    }
}

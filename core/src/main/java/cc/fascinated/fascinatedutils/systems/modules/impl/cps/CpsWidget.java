package cc.fascinated.fascinatedutils.systems.modules.impl.cps;

import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.platform.client.view.ClientView;
import cc.fascinated.fascinatedutils.platform.gui.text.TextService;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.common.setting.impl.BooleanSetting;
import cc.fascinated.fascinatedutils.systems.hud.appearance.HudDefaults;
import cc.fascinated.fascinatedutils.systems.hud.HudHostModule;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleId;
import cc.fascinated.fascinatedutils.systems.modules.impl.cps.hud.CpsHudPanel;
import lombok.Getter;

@Getter
public class CpsWidget extends HudHostModule {
    private final BooleanSetting splitMouseButtons = BooleanSetting.builder().id("split_mouse_buttons")

            .defaultValue(false).categoryDisplayKey(APPEARANCE_CATEGORY_DISPLAY_KEY).build();


    public CpsWidget(Translator translator, ClientView clientView, TextService textService) {
        super(translator, textService, ModuleId.CPS_WIDGET, ModUiTextures.MOUSE, HudDefaults.builder().build());
        addAppearanceSettings(true);
        addSetting(splitMouseButtons);
        MouseClickRateTracker mouseClickRateTracker = new MouseClickRateTracker(clientView);
        registerHudPanel(new CpsHudPanel(this, textService, mouseClickRateTracker));
        mouseClickRateTracker.register();
    }
}

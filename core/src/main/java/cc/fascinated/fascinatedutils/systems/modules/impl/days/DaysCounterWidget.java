package cc.fascinated.fascinatedutils.systems.modules.impl.days;

import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.platform.gui.text.TextService;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.systems.hud.appearance.HudDefaults;
import cc.fascinated.fascinatedutils.systems.hud.HudHostModule;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleId;
import cc.fascinated.fascinatedutils.systems.modules.impl.days.hud.DaysHudPanel;
import cc.fascinated.fascinatedutils.platform.client.view.ClientView;
import cc.fascinated.fascinatedutils.platform.client.player.PlayerView;

public class DaysCounterWidget extends HudHostModule {


    public DaysCounterWidget(Translator translator, ClientView clientView, PlayerView playerView, TextService textService) {
        super(translator, textService, ModuleId.DAYS_COUNTER_WIDGET, ModUiTextures.CALENDAR, HudDefaults.builder().build());
        addAppearanceSettings(true);
        registerHudPanel(new DaysHudPanel(this, textService, clientView, playerView));
    }
}

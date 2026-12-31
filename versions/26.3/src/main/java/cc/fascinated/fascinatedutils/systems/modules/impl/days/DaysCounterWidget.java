package cc.fascinated.fascinatedutils.systems.modules.impl.days;

import cc.fascinated.fascinatedutils.platform.gui.TextService;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.systems.hud.HudDefaults;
import cc.fascinated.fascinatedutils.systems.hud.HudHostModule;
import cc.fascinated.fascinatedutils.systems.modules.ModuleId;
import cc.fascinated.fascinatedutils.systems.modules.impl.days.hud.DaysHudPanel;
import cc.fascinated.fascinatedutils.platform.client.ClientView;
import cc.fascinated.fascinatedutils.platform.client.PlayerView;

public class DaysCounterWidget extends HudHostModule {


    public DaysCounterWidget(Translator translator, ClientView clientView, PlayerView playerView, TextService textService) {
        super(translator, textService, ModuleId.DAYS_COUNTER_WIDGET, "days_counter", "Days Counter", HudDefaults.builder().build());
        addAppearanceSettings(true);
        registerHudPanel(new DaysHudPanel(this, textService, clientView, playerView));
    }
}

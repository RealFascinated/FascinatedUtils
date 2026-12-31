package cc.fascinated.fascinatedutils.systems.modules.impl.wawla;

import cc.fascinated.fascinatedutils.platform.gui.text.TextService;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.platform.hud.target.TargetProbe;
import cc.fascinated.fascinatedutils.systems.hud.appearance.HudDefaults;
import cc.fascinated.fascinatedutils.systems.hud.HudHostModule;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleId;
import cc.fascinated.fascinatedutils.systems.modules.impl.wawla.hud.WawlaHudPanel;

public class WawlaWidget extends HudHostModule {

    public WawlaWidget(Translator translator, TargetProbe targetProbe, TextService textService) {
        super(translator, textService, ModuleId.WAWLA_WIDGET, "wawla", "WAWLA", HudDefaults.builder().build());
        addAppearanceSettings(false);

        registerHudPanel(new WawlaHudPanel(this, textService, targetProbe));
    }
}

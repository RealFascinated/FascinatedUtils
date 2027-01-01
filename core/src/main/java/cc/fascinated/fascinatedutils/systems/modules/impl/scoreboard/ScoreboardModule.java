package cc.fascinated.fascinatedutils.systems.modules.impl.scoreboard;

import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.platform.gui.text.TextService;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.common.setting.impl.BooleanSetting;
import cc.fascinated.fascinatedutils.systems.hud.appearance.HudDefaults;
import cc.fascinated.fascinatedutils.systems.hud.HudHostModule;
import cc.fascinated.fascinatedutils.systems.hud.anchor.HUDWidgetAnchor;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleId;
import cc.fascinated.fascinatedutils.systems.modules.impl.scoreboard.hud.ScoreboardHudPanel;
import cc.fascinated.fascinatedutils.platform.hud.view.SidebarView;

public class ScoreboardModule extends HudHostModule {

    private final BooleanSetting hideScoreboardLines = BooleanSetting.builder().id("hide_scoreboard_lines").defaultValue(true).categoryDisplayKey(APPEARANCE_CATEGORY_DISPLAY_KEY).build();

    public ScoreboardModule(Translator translator, SidebarView sidebarView, TextService textService) {
        super(translator, textService, ModuleId.SCOREBOARD, ModUiTextures.LIST_NUMBERS, HudDefaults.builder().defaultState(true).defaultAnchor(HUDWidgetAnchor.RIGHT).defaultXOffset(0).defaultYOffset(0).build());
        addSetting(hideScoreboardLines);
        addAppearanceSettings(false);
        registerHudPanel(new ScoreboardHudPanel(this, textService, sidebarView));
    }

    public boolean scoreboardHideScoreLines() {
        return hideScoreboardLines.getValue();
    }
}


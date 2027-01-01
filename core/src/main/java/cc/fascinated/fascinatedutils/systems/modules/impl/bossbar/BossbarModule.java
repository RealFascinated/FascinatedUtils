package cc.fascinated.fascinatedutils.systems.modules.impl.bossbar;

import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.platform.gui.text.TextService;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.platform.gui.asset.GuiAssets;
import cc.fascinated.fascinatedutils.common.setting.impl.BooleanSetting;
import cc.fascinated.fascinatedutils.systems.hud.appearance.HudDefaults;
import cc.fascinated.fascinatedutils.systems.hud.HudHostModule;
import cc.fascinated.fascinatedutils.systems.hud.anchor.HUDWidgetAnchor;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleId;
import cc.fascinated.fascinatedutils.systems.modules.impl.bossbar.hud.BossbarHudPanel;
import cc.fascinated.fascinatedutils.platform.hud.view.BossBarView;

public class BossbarModule extends HudHostModule {

    public static final float BOSS_BAR_WIDTH = 182f;

    private final BooleanSetting hideBar = BooleanSetting.builder().id("hide_bar").defaultValue(false).categoryDisplayKey(APPEARANCE_CATEGORY_DISPLAY_KEY).build();

    public BossbarModule(Translator translator, GuiAssets assets, BossBarView bossBarView, TextService textService) {
        super(translator, textService, ModuleId.BOSSBAR, ModUiTextures.HEART, HudDefaults.builder().defaultState(true).defaultAnchor(HUDWidgetAnchor.TOP).defaultXOffset(0).defaultYOffset(5).build());
        addSetting(hideBar);
        addAppearanceSettings(false);
        registerHudPanel(new BossbarHudPanel(this, textService, assets, bossBarView));
    }

    @Override
    protected boolean appearanceDefaultShowBackground() {
        return false;
    }

    @Override
    protected float appearanceDefaultPadding() {
        return 0f;
    }

    public boolean bossbarHudHideBarGraphic() {
        return hideBar.isEnabled();
    }
}

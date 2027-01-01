package cc.fascinated.fascinatedutils.systems.modules.impl.ping;

import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.platform.gui.text.TextService;
import cc.fascinated.fascinatedutils.platform.client.view.ClientView;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.common.setting.impl.BooleanSetting;
import cc.fascinated.fascinatedutils.systems.hud.appearance.HudDefaults;
import cc.fascinated.fascinatedutils.systems.hud.HudHostModule;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleId;
import cc.fascinated.fascinatedutils.systems.modules.impl.ping.hud.PingHudPanel;
import lombok.Getter;

@Getter
public class PingWidget extends HudHostModule {
    private final ClientView clientView;

    private final BooleanSetting usePingColor = BooleanSetting.builder().id("use_ping_color").defaultValue(true).categoryDisplayKey(APPEARANCE_CATEGORY_DISPLAY_KEY).build();


    public PingWidget(Translator translator, ClientView clientView, TextService textService) {
        super(translator, textService, ModuleId.PING_WIDGET, ModUiTextures.WIFI, HudDefaults.builder().build());
        this.clientView = clientView;
        addAppearanceSettings(true);
        addSetting(usePingColor);
        registerHudPanel(new PingHudPanel(this, textService));
    }

    /**
     * Resolved tab-list latency for the local player, or {@code 0} when unknown.
     *
     * @return ping in milliseconds
     */
    public int resolvedPingMs() {
        return clientView.pingMillis();
    }
}

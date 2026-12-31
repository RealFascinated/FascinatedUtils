package cc.fascinated.fascinatedutils.systems.modules.impl.ping;

import cc.fascinated.fascinatedutils.platform.client.ClientView;
import cc.fascinated.fascinatedutils.platform.client.MinecraftClientView;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.common.setting.impl.BooleanSetting;
import cc.fascinated.fascinatedutils.systems.hud.HudDefaults;
import cc.fascinated.fascinatedutils.systems.hud.HudHostModule;
import cc.fascinated.fascinatedutils.systems.modules.ModuleId;
import cc.fascinated.fascinatedutils.systems.modules.impl.ping.hud.PingHudPanel;
import lombok.Getter;

@Getter
public class PingWidget extends HudHostModule {
    private static final ClientView CLIENT_VIEW = new MinecraftClientView();

    private final BooleanSetting usePingColor = BooleanSetting.builder().id("use_ping_color").defaultValue(true).categoryDisplayKey(APPEARANCE_CATEGORY_DISPLAY_KEY).build();


    public PingWidget(Translator translator) {
        super(translator, ModuleId.PING_WIDGET, "ping", "Ping", HudDefaults.builder().build());
        addAppearanceSettings(true);
        addSetting(usePingColor);
        registerHudPanel(new PingHudPanel(this));
    }

    /**
     * Resolved tab-list latency for the local player, or {@code 0} when unknown.
     *
     * @return ping in milliseconds
     */
    public int resolvedPingMs() {
        return CLIENT_VIEW.pingMillis();
    }
}

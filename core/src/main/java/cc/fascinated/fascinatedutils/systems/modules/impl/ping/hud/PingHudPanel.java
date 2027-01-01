package cc.fascinated.fascinatedutils.systems.modules.impl.ping.hud;

import cc.fascinated.fascinatedutils.platform.gui.text.TextService;
import cc.fascinated.fascinatedutils.common.color.Colors;
import cc.fascinated.fascinatedutils.common.color.PingColors;
import cc.fascinated.fascinatedutils.systems.hud.HudHostModule;
import cc.fascinated.fascinatedutils.systems.hud.panel.MiniMessageHudPanel;
import cc.fascinated.fascinatedutils.systems.modules.impl.ping.PingWidget;

import java.util.List;
import java.util.concurrent.TimeUnit;

public class PingHudPanel extends MiniMessageHudPanel {

    private static final long UPDATE_INTERVAL_NANOS = TimeUnit.MILLISECONDS.toNanos(1_000L);

    private final PingWidget pingWidget;

    public PingHudPanel(PingWidget pingWidget, TextService textService) {
        super(pingWidget, textService, "ping", HudHostModule.UTILITY_WIDGET_MIN_WIDTH, UPDATE_INTERVAL_NANOS);
        this.pingWidget = pingWidget;
    }

    @Override
    protected List<String> computeMiniMessageLines(float deltaSeconds, boolean editorMode) {
        int pingMs = pingWidget.getClientView().pingMillis();
        if (pingMs <= 0) {
            return List.of("<yellow>... <white>ms");
        }

        int color = pingWidget.getUsePingColor().isEnabled() ? PingColors.getPingColor(pingMs) : 0xFFFFFFFF;
        return List.of("<color:" + Colors.rgbHex(color) + ">" + pingMs + "</color> ms");
    }
}

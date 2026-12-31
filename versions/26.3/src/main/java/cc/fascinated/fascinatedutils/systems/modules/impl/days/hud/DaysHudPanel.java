package cc.fascinated.fascinatedutils.systems.modules.impl.days.hud;

import cc.fascinated.fascinatedutils.platform.client.ClientView;
import cc.fascinated.fascinatedutils.platform.client.MinecraftClientView;
import cc.fascinated.fascinatedutils.platform.client.MinecraftPlayerView;
import cc.fascinated.fascinatedutils.platform.client.PlayerView;
import cc.fascinated.fascinatedutils.systems.hud.HudHostModule;
import cc.fascinated.fascinatedutils.systems.hud.panel.MiniMessageHudPanel;
import cc.fascinated.fascinatedutils.systems.modules.impl.days.DaysCounterWidget;

import java.util.List;
import java.util.concurrent.TimeUnit;

public class DaysHudPanel extends MiniMessageHudPanel {

    private static final ClientView CLIENT_VIEW = new MinecraftClientView();
    private static final PlayerView PLAYER_VIEW = new MinecraftPlayerView();
    private static final long UPDATE_INTERVAL_NANOS = TimeUnit.MILLISECONDS.toNanos(500L);

    public DaysHudPanel(DaysCounterWidget daysWidget) {
        super(daysWidget, "days", HudHostModule.UTILITY_WIDGET_MIN_WIDTH, UPDATE_INTERVAL_NANOS);
    }

    @Override
    protected List<String> computeMiniMessageLines(float deltaSeconds, boolean editorMode) {
        if (editorMode && !CLIENT_VIEW.inWorld()) {
            return List.of(hudText("day") + " <white>124");
        }
        if (!CLIENT_VIEW.inWorld()) {
            return List.of("<grey>" + hudText("day") + " —</grey>");
        }
        return List.of(hudText("day") + " <white>" + PLAYER_VIEW.worldDay());
    }
}

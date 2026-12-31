package cc.fascinated.fascinatedutils.systems.modules.impl.days.hud;

import cc.fascinated.fascinatedutils.platform.gui.text.TextService;
import cc.fascinated.fascinatedutils.platform.client.view.ClientView;
import cc.fascinated.fascinatedutils.platform.client.player.PlayerView;
import cc.fascinated.fascinatedutils.systems.hud.HudHostModule;
import cc.fascinated.fascinatedutils.systems.hud.panel.MiniMessageHudPanel;
import cc.fascinated.fascinatedutils.systems.modules.impl.days.DaysCounterWidget;

import java.util.List;
import java.util.concurrent.TimeUnit;

public class DaysHudPanel extends MiniMessageHudPanel {

    private final ClientView clientView;
    private final PlayerView playerView;
    private static final long UPDATE_INTERVAL_NANOS = TimeUnit.MILLISECONDS.toNanos(500L);

    public DaysHudPanel(DaysCounterWidget daysWidget, TextService textService, ClientView clientView, PlayerView playerView) {
        super(daysWidget, textService, "days", HudHostModule.UTILITY_WIDGET_MIN_WIDTH, UPDATE_INTERVAL_NANOS);
        this.clientView = clientView;
        this.playerView = playerView;
    }

    @Override
    protected List<String> computeMiniMessageLines(float deltaSeconds, boolean editorMode) {
        if (editorMode && !clientView.inWorld()) {
            return List.of(hudText("day") + " <white>124");
        }
        if (!clientView.inWorld()) {
            return List.of("<grey>" + hudText("day") + " —</grey>");
        }
        return List.of(hudText("day") + " <white>" + playerView.worldDay());
    }
}

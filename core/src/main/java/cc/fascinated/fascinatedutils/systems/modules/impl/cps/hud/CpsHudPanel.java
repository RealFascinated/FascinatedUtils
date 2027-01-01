package cc.fascinated.fascinatedutils.systems.modules.impl.cps.hud;

import cc.fascinated.fascinatedutils.platform.gui.text.TextService;
import cc.fascinated.fascinatedutils.common.setting.impl.BooleanSetting;
import cc.fascinated.fascinatedutils.systems.modules.impl.cps.MouseClickRateTracker;
import cc.fascinated.fascinatedutils.systems.hud.HudHostModule;
import cc.fascinated.fascinatedutils.systems.hud.panel.MiniMessageHudPanel;
import cc.fascinated.fascinatedutils.systems.modules.impl.cps.CpsWidget;

import java.util.List;

public class CpsHudPanel extends MiniMessageHudPanel {

    private final CpsWidget cpsWidget;
    private final MouseClickRateTracker mouseClickRateTracker;

    /**
     * Creates the CPS panel.
     *
     * @param cpsWidget the module that owns the panel's settings
     * @param textService measures and lays out the panel text
     * @param mouseClickRateTracker supplies the clicks per second shown by the panel
     */
    public CpsHudPanel(CpsWidget cpsWidget, TextService textService, MouseClickRateTracker mouseClickRateTracker) {
        super(cpsWidget, textService, "cps", HudHostModule.UTILITY_WIDGET_MIN_WIDTH);
        this.cpsWidget = cpsWidget;
        this.mouseClickRateTracker = mouseClickRateTracker;
    }

    @Override
    protected List<String> computeMiniMessageLines(float deltaSeconds, boolean editorMode) {
        BooleanSetting splitButtons = cpsWidget.getSplitMouseButtons();
        int leftClicksPerSecond = mouseClickRateTracker.leftClicksPerSecond();
        int rightClicksPerSecond = mouseClickRateTracker.rightClicksPerSecond();
        if (splitButtons.isEnabled()) {
            return List.of("%s <grey>|</grey> %s %s".formatted(leftClicksPerSecond, rightClicksPerSecond, hudText("cps")));
        }
        return List.of(mouseClickRateTracker.combinedClicksPerSecond() + " " + hudText("cps"));
    }
}

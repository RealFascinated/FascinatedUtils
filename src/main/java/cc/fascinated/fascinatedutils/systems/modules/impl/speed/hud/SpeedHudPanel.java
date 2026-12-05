package cc.fascinated.fascinatedutils.systems.modules.impl.speed.hud;

import cc.fascinated.fascinatedutils.common.setting.impl.BooleanSetting;
import cc.fascinated.fascinatedutils.systems.hud.HudHostModule;
import cc.fascinated.fascinatedutils.systems.hud.panel.MiniMessageHudPanel;
import cc.fascinated.fascinatedutils.systems.modules.impl.speed.SpeedWidget;
import cc.fascinated.fascinatedutils.systems.settings.Settings;
import cc.fascinated.fascinatedutils.systems.settings.UnitSystem;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class SpeedHudPanel extends MiniMessageHudPanel {

    private final SpeedWidget speedWidget;

    public SpeedHudPanel(SpeedWidget speedWidget) {
        super(speedWidget, "speed", HudHostModule.UTILITY_WIDGET_MIN_WIDTH);
        this.speedWidget = speedWidget;
    }

    @Override
    protected List<String> computeMiniMessageLines(float deltaSeconds, boolean editorMode) {
        UnitSystem unitSystem = Settings.INSTANCE.getUnits().getValue();
        float currentSpeed = speedWidget.getCurrentSpeed();
        if (!Float.isFinite(currentSpeed)) {
            return List.of("<grey>" + hudText("unavailable") + "</grey>");
        }
        List<String> lines = new ArrayList<>();
        lines.add(String.format(Locale.ENGLISH, "%.2f %s", unitSystem.convertSpeed(currentSpeed), unitSystem.speedUnitName()));
        BooleanSetting showPeak = speedWidget.getShowPeak();
        if (showPeak.isEnabled() && speedWidget.getBufferCount() > 0) {
            lines.add(String.format(Locale.ENGLISH, "<grey>%s</grey> %.2f", hudText("peak"), unitSystem.convertSpeed(speedWidget.sampledPeakSpeed())));
        }
        BooleanSetting showAverage = speedWidget.getShowAverage();
        if (showAverage.isEnabled() && speedWidget.getBufferCount() > 0) {
            lines.add(String.format(Locale.ENGLISH, "<grey>%s</grey> %.2f", hudText("average"), unitSystem.convertSpeed(speedWidget.sampledAverageSpeed())));
        }
        return lines;
    }
}

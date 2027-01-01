package cc.fascinated.fascinatedutils.systems.modules.impl.clock.hud;

import cc.fascinated.fascinatedutils.platform.gui.text.TextService;
import cc.fascinated.fascinatedutils.systems.hud.panel.MiniMessageHudPanel;
import cc.fascinated.fascinatedutils.systems.modules.impl.clock.ClockWidget;
import cc.fascinated.fascinatedutils.systems.settings.Settings;
import cc.fascinated.fascinatedutils.systems.settings.TimeFormat;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ClockHudPanel extends MiniMessageHudPanel {

    private final Map<String, DateTimeFormatter> formatterCache = new HashMap<>();
    private final ClockWidget clockWidget;
    private final Settings settings;

    public ClockHudPanel(ClockWidget clockWidget, TextService textService, Settings settings) {
        super(clockWidget, textService, "clock", 0f);
        this.settings = settings;
        this.clockWidget = clockWidget;
    }

    @Override
    protected List<String> computeMiniMessageLines(float deltaSeconds, boolean editorMode) {
        return List.of(LocalDateTime.now().format(getFormatter(buildPattern())));
    }

    /**
     * Builds the full date and time pattern from the clock's date setting, the seconds setting and the global time format.
     *
     * @return the pattern to format the current date and time with
     */
    private String buildPattern() {
        TimeFormat timeFormat = settings.getTimeFormat().getValue();
        String timePattern = clockWidget.showSecondsSetting().isEnabled() ? timeFormat.getPatternWithSeconds() : timeFormat.getPattern();
        String datePattern = clockWidget.clockFormatSetting().getValue().getDatePattern();
        return datePattern.isEmpty() ? timePattern : datePattern + ", " + timePattern;
    }

    private DateTimeFormatter getFormatter(String pattern) {
        return formatterCache.computeIfAbsent(pattern, DateTimeFormatter::ofPattern);
    }
}

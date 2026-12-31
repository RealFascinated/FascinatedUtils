package cc.fascinated.fascinatedutils.gui.screens.impl.settings.layout;

import cc.fascinated.fascinatedutils.gui.core.geometry.UiScale;
import cc.fascinated.fascinatedutils.gui.theme.UiMetrics;
import lombok.Getter;

/**
 * Window and content geometry of the settings shell for the current screen size.
 */
@Getter
public class SettingsLayout {

    public static final int WINDOW_PADDING = UiMetrics.SPACE_SM;
    public static final int SIDEBAR_WIDTH = 150;
    public static final int GAP = UiMetrics.SPACE_SM;
    public static final int CONTROL_HEIGHT = UiMetrics.CONTROL_HEIGHT;

    private static final int MAX_WIDTH = 940;
    private static final int MAX_HEIGHT = 580;
    private static final int MIN_WIDTH = 560;
    private static final int MIN_HEIGHT = 320;
    private static final int SCREEN_MARGIN = 20;
    private static final int MIN_TILE_WIDTH = 150;
    private static final int WIDE_GRID_THRESHOLD = 4;
    private static final int SCROLLBAR_RESERVE = 12;

    private final int windowWidth;
    private final int windowHeight;
    private final int mainWidth;
    private final int contentHeight;
    private final int gridColumns;
    private final int tileWidth;

    /**
     * Computes the geometry from the current screen size.
     *
     * @param scale the current screen canvas scale
     */
    public SettingsLayout(UiScale scale) {
        windowWidth = (int) Math.clamp(scale.screenWidth() - 2 * SCREEN_MARGIN, MIN_WIDTH, MAX_WIDTH);
        windowHeight = (int) Math.clamp(scale.screenHeight() - 2 * SCREEN_MARGIN, MIN_HEIGHT, MAX_HEIGHT);
        mainWidth = windowWidth - 3 * WINDOW_PADDING - SIDEBAR_WIDTH;
        contentHeight = windowHeight - 2 * WINDOW_PADDING - CONTROL_HEIGHT - GAP;
        int baseColumns = Math.max(2, (mainWidth - SCROLLBAR_RESERVE + GAP) / (MIN_TILE_WIDTH + GAP));
        gridColumns = baseColumns >= WIDE_GRID_THRESHOLD ? baseColumns + 1 : baseColumns;
        tileWidth = (mainWidth - SCROLLBAR_RESERVE - (gridColumns - 1) * GAP) / gridColumns;
    }
}

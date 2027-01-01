package cc.fascinated.fascinatedutils.gui.screens.impl.settings.layout;

import cc.fascinated.fascinatedutils.gui.core.geometry.UiScale;
import cc.fascinated.fascinatedutils.gui.node.layout.linear.ScrollColumnNode;
import cc.fascinated.fascinatedutils.gui.theme.UiMetrics;
import lombok.Getter;

/**
 * Window and content geometry of the settings shell for the current screen size. The window is a sidebar and a main
 * column; the brand row and the main header share one {@link UiMetrics#BAR_HEIGHT} line, and a single divider runs beneath both.
 */
@Getter
public class SettingsLayout {

    public static final int SIDEBAR_WIDTH = 148;
    public static final int CONTROL_HEIGHT = UiMetrics.CONTROL_HEIGHT;    public static final int DIVIDER_THICKNESS = 1;
    /**
     * Horizontal space kept between the main column's left and right edges and its content.
     */
    public static final int CONTENT_PADDING_X = 17;
    /**
     * Vertical space kept between the main column's top edge and its content, and below a scrolling list's last item
     * once the list is scrolled to its end.
     */
    public static final int CONTENT_PADDING_Y = 13;
    /**
     * Horizontal space between the cells of a grid.
     */
    public static final int CELL_GAP_X = 11;
    /**
     * Vertical space between the cells of a grid and between stacked items.
     */
    public static final int CELL_GAP_Y = 10;

    /**
     * Narrowest grid cell that fits the longest module name beside its gear and switch.
     */
    private static final int MIN_GRID_CELL_WIDTH = 250;
    private static final int MAX_GRID_COLUMNS = 2;
    /**
     * Largest window size, kept at a 3:2 ratio. Smaller screens scale both sides by the same factor.
     */
    private static final int MAX_WIDTH = 780;
    private static final int MAX_HEIGHT = 520;
    /**
     * Smallest window size, also 3:2 so that the floor scales in step with the window.
     */
    private static final int MIN_WIDTH = 480;
    private static final int MIN_HEIGHT = 320;
    private static final int SCREEN_MARGIN = 20;
    private final int windowWidth;
    private final int windowHeight;
    private final int mainWidth;
    private final int contentHeight;
    private final int gridColumns;
    private final int gridCellWidth;
    /**
     * Width of a scrolling list's content, which ends where its reserved scrollbar space begins.
     */
    private final int listWidth;

    /**
     * Computes the geometry from the current screen size.
     *
     * @param scale the current screen canvas scale
     */
    public SettingsLayout(UiScale scale) {
        double fitScale = Math.min(1.0, Math.min(
                (scale.screenWidth() - 2 * SCREEN_MARGIN) / (double) MAX_WIDTH,
                (scale.screenHeight() - 2 * SCREEN_MARGIN) / (double) MAX_HEIGHT));
        double minimumScale = Math.max((double) MIN_WIDTH / MAX_WIDTH, (double) MIN_HEIGHT / MAX_HEIGHT);
        double windowScale = Math.max(minimumScale, fitScale);
        windowWidth = (int) Math.round(MAX_WIDTH * windowScale);
        windowHeight = (int) Math.round(MAX_HEIGHT * windowScale);
        mainWidth = windowWidth - SIDEBAR_WIDTH;
        int contentWidth = mainWidth - 2 * CONTENT_PADDING_X;
        contentHeight = windowHeight - UiMetrics.BAR_HEIGHT - DIVIDER_THICKNESS - CONTENT_PADDING_Y;
        listWidth = contentWidth - ScrollColumnNode.SCROLLBAR_RESERVE;
        gridColumns = Math.clamp((listWidth + CELL_GAP_X) / (MIN_GRID_CELL_WIDTH + CELL_GAP_X), 1, MAX_GRID_COLUMNS);
        gridCellWidth = (listWidth - CELL_GAP_X * (gridColumns - 1)) / gridColumns;
    }
}

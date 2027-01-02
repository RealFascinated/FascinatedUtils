package cc.fascinated.fascinatedutils.gui.node.control;

import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.gui.components.ScrollHost;
import cc.fascinated.fascinatedutils.gui.layout.node.PositionedNode;
import cc.fascinated.fascinatedutils.gui.node.display.panel.CardNode;
import cc.fascinated.fascinatedutils.gui.node.layout.linear.ScrollColumnNode;
import cc.fascinated.fascinatedutils.gui.render.AlumiteGuiRenderer;
import cc.fascinated.fascinatedutils.gui.theme.TextSize;
import cc.fascinated.fascinatedutils.gui.theme.UiMetrics;
import cc.fascinated.fascinatedutils.gui.theme.UiTheme;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * The list of a dropdown: an opaque panel with one row per option, scrolling once the options no longer fit. A check
 * mark shows the current option and the fill follows the pointer, so the two never look alike. Rows are inset evenly and
 * their corners are concentric with the panel's. Labels start where the label of the control above them starts.
 *
 * @param <T> the type of the options
 */
public class DropdownMenuNode<T> extends PositionedNode<DropdownMenuNode<T>> {

    /**
     * Most rows shown at once before the list scrolls.
     */
    private static final int MAX_VISIBLE_ROWS = 8;
    private static final int ROW_HEIGHT = UiMetrics.COMPACT_CONTROL_HEIGHT;
    private static final int ROW_GAP = 2;
    private static final int PADDING = UiMetrics.SPACE_XS;
    /**
     * Together with the panel padding this equals the padding of a button, which lines the labels up with the control's.
     */
    private static final int ROW_HORIZONTAL_PADDING = 7;
    private static final int CHECK_SIZE = 14;
    private static final int CHECK_GAP = 10;
    /**
     * Panel padding right of the scrollbar. The scroll column keeps its own margin there, and both add up to the padding.
     */
    private static final int SCROLLBAR_EDGE_PADDING = 2;

    private final List<String> labels;

    /**
     * Height the list takes for a number of visible rows, padding included.
     *
     * @param visibleRows the number of rows that are shown at once, at least one
     * @return the list height in pixels
     */
    public static int heightFor(int visibleRows) {
        return rowsHeight(visibleRows) + 2 * PADDING;
    }

    /**
     * Number of rows that fit in a height, limited to the option count and the most rows a list shows, and never fewer
     * than one.
     *
     * @param optionCount     the number of options in the list
     * @param availableHeight the height in pixels the list may take
     * @return the number of rows to show at once
     */
    public static int visibleRowsFor(int optionCount, int availableHeight) {
        int rowsThatFit = (availableHeight - 2 * PADDING + ROW_GAP) / (ROW_HEIGHT + ROW_GAP);
        return Math.clamp(rowsThatFit, 1, Math.min(optionCount, MAX_VISIBLE_ROWS));
    }

    /**
     * Width the list needs to show its widest option beside a check mark and a scrollbar.
     *
     * @param renderFrame the active renderer, used to measure the labels
     * @param labels      the labels of every option
     * @return the list width in pixels
     */
    public static int widthFor(AlumiteGuiRenderer renderFrame, List<String> labels) {
        int widestLabel = 0;
        for (String label : labels) {
            widestLabel = Math.max(widestLabel, renderFrame.measureTextWidth(label, false, TextSize.BODY));
        }
        return PADDING + ROW_HORIZONTAL_PADDING + widestLabel + CHECK_GAP + CHECK_SIZE + ROW_HORIZONTAL_PADDING
                + ScrollColumnNode.SCROLLBAR_RESERVE + SCROLLBAR_EDGE_PADDING;
    }

    private static int rowsHeight(int rowCount) {
        return rowCount * ROW_HEIGHT + (rowCount - 1) * ROW_GAP;
    }

    /**
     * Creates the list. It opens scrolled so that the current option is in view.
     *
     * @param options        the options to list, in display order
     * @param labelFormatter turns an option into the text of its row
     * @param selected       the current option, marked with a check
     * @param visibleRows    the number of rows shown at once before the list scrolls
     * @param onSelect       receives the option whose row was pressed
     */
    public DropdownMenuNode(List<T> options, Function<T, String> labelFormatter, T selected, int visibleRows, Consumer<T> onSelect) {
        labels = options.stream().map(labelFormatter).toList();
        height(heightFor(visibleRows));

        int rowsAboveSelected = options.indexOf(selected) - visibleRows / 2;
        ScrollColumnNode list = new ScrollColumnNode().setGap(ROW_GAP).startScrolledTo(rowsAboveSelected * (ROW_HEIGHT + ROW_GAP));
        for (T option : options) {
            boolean current = option.equals(selected);
            ButtonNode row = new ButtonNode(() -> labelFormatter.apply(option))
                    .setVariant(ButtonNode.ButtonVariant.GHOST)
                    .setLabelColorResolver(current ? UiTheme::textPrimary : UiTheme::textMuted)
                    .setLeftAlignLabel(true)
                    .setRightIcon(current ? ModUiTextures.CHECK.texture() : null)
                    .setIconSize(CHECK_SIZE)
                    .setHorizontalPadding(ROW_HORIZONTAL_PADDING)
                    .setCornerRadius(UiMetrics.PANEL_RADIUS - PADDING)
                    .hideFocusRing()
                    .setOnPress(() -> onSelect.accept(option));
            row.fullWidth().height(ROW_HEIGHT);
            list.addChild(row);
        }

        CardNode panel = new CardNode().full()
                .setFillResolver(UiTheme::menuFill)
                .setCornerRadius(UiMetrics.PANEL_RADIUS);
        boolean scrolls = visibleRows < options.size();
        panel.addChild(new ScrollHost(list, rowsHeight(visibleRows))
                .left(PADDING)
                .right(scrolls ? SCROLLBAR_EDGE_PADDING : PADDING)
                .top(PADDING));
        addChild(panel);
    }

    @Override
    protected int intrinsicWidth(AlumiteGuiRenderer renderFrame, int parentWidth) {
        return widthFor(renderFrame, labels);
    }
}

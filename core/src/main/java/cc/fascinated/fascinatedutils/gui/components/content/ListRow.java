package cc.fascinated.fascinatedutils.gui.components.content;

import cc.fascinated.fascinatedutils.gui.components.IconSlot;
import cc.fascinated.fascinatedutils.gui.layout.node.PositionedNode;
import cc.fascinated.fascinatedutils.gui.node.display.panel.CardNode;
import cc.fascinated.fascinatedutils.gui.node.display.text.ParagraphNode;
import cc.fascinated.fascinatedutils.gui.theme.TextSize;
import cc.fascinated.fascinatedutils.gui.theme.UiMetrics;
import cc.fascinated.fascinatedutils.gui.theme.UiTheme;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * The card one entry of a list is shown on, so module, profile and waypoint rows share one surface, height, padding and
 * spacing. Icon buttons inside belong in an {@link IconSlot}.
 */
public class ListRow extends CardNode {

    /**
     * Creates an empty row.
     */
    public ListRow() {
        setNoBorder();
        setFillResolver(UiTheme::buttonFill);
        height(UiMetrics.LIST_ROW_HEIGHT);
    }

    /**
     * The name of a row's entry: one line, cut with an ellipsis, the same size in every list.
     *
     * @param text supplies the name
     * @param width the room the name has, usually from {@link #remainingWidth}
     * @return the name node, ready to add
     */
    public static ParagraphNode name(Supplier<String> text, int width) {
        return new ParagraphNode(text)
                .setTextSize(TextSize.COMPACT)
                .setMaxLines(1)
                .width(width).alignY(0.5f);
    }

    /**
     * Width left for a row's flexible item, usually its name, once the other items and the spacing are taken.
     *
     * @param rowWidth the width of the row
     * @param otherWidths the widths of every other item in the row
     * @return the remaining width, never negative
     */
    public static int remainingWidth(int rowWidth, int... otherWidths) {
        int remaining = rowWidth - 2 * UiMetrics.LIST_ROW_PADDING - otherWidths.length * IconSlot.ROW_GAP;
        for (int otherWidth : otherWidths) {
            remaining -= otherWidth;
        }
        return Math.max(0, remaining);
    }

    /**
     * Fills the row, left to right.
     *
     * @param items adds the row's children
     * @return this row
     */
    public ListRow setItems(Consumer<PositionedNode<?>> items) {
        setContents(content -> {
            content.rowGap(IconSlot.ROW_GAP);
            content.left(UiMetrics.LIST_ROW_PADDING).right(UiMetrics.LIST_ROW_PADDING);
            items.accept(content);
        });
        return this;
    }
}

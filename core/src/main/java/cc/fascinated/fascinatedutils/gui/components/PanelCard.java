package cc.fascinated.fascinatedutils.gui.components;

import cc.fascinated.fascinatedutils.gui.layout.node.PositionedNode;
import cc.fascinated.fascinatedutils.gui.node.display.panel.CardNode;
import cc.fascinated.fascinatedutils.gui.node.layout.DividerNode;
import cc.fascinated.fascinatedutils.gui.theme.UiMetrics;
import cc.fascinated.fascinatedutils.gui.theme.UiTheme;

import java.util.function.Consumer;

/**
 * Window-level card used as the body of a screen: panel fill, subtle border and an optional header bar above a divider.
 */
public class PanelCard extends CardNode {

    /**
     * Space kept between a window's left and right edges and its header items and content.
     */
    public static final int INSET = 17;
    /**
     * Distance from the window's top edge to where the content under the header bar starts.
     */
    public static final int CONTENT_TOP = UiMetrics.BAR_HEIGHT + 1;

    /**
     * Creates a card with the panel fill, subtle border and blurred backdrop.
     */
    public PanelCard() {
        setFillResolver(UiTheme::panelFill);
        setBorderResolver(UiTheme::panelBorder);
        setBackdrop(true);
        setCornerRadius(UiMetrics.PANEL_RADIUS);
    }

    /**
     * Adds the header bar and the divider beneath it. The header is a row spaced by {@link IconSlot#ROW_GAP}, so ghost
     * icon buttons in it belong in an {@link IconSlot}.
     *
     * @param items adds the header's children, left to right
     * @return this card
     */
    public PanelCard setBar(Consumer<PositionedNode<?>> items) {
        PositionedNode<?> row = new PositionedNode<>()
                .left(INSET).right(INSET)
                .top((UiMetrics.BAR_HEIGHT - UiMetrics.CONTROL_HEIGHT) / 2).height(UiMetrics.CONTROL_HEIGHT)
                .rowGap(IconSlot.ROW_GAP);
        items.accept(row);
        addChild(row);
        addChild(new DividerNode().fullWidth().top(UiMetrics.BAR_HEIGHT).height(CONTENT_TOP - UiMetrics.BAR_HEIGHT));
        return this;
    }
}

package cc.fascinated.fascinatedutils.gui.screens.impl.screenshot;

import cc.fascinated.fascinatedutils.gui.components.IconSlot;
import cc.fascinated.fascinatedutils.gui.components.PanelCard;
import cc.fascinated.fascinatedutils.gui.layout.node.PositionedNode;
import cc.fascinated.fascinatedutils.gui.node.display.RectNode;
import cc.fascinated.fascinatedutils.gui.theme.UiMetrics;
import cc.fascinated.fascinatedutils.gui.theme.UiTheme;

import java.util.function.Consumer;

/**
 * Square full-screen sheet shared by the screenshot screens: a header row and a 1px divider, with the content below.
 */
class ScreenshotSheet extends PositionedNode<ScreenshotSheet> {

    private static final int DIVIDER_HEIGHT = 1;

    /**
     * Distance from the top of the screen to where the content under the header starts.
     */
    static final int CONTENT_TOP = UiMetrics.BAR_HEIGHT + DIVIDER_HEIGHT;

    /**
     * Creates the sheet. Its header is a row spaced by {@link IconSlot#ROW_GAP}, so ghost icon buttons in it belong in
     * an {@link IconSlot}.
     *
     * @param headerItems adds the header's children, left to right
     */
    ScreenshotSheet(Consumer<PositionedNode<?>> headerItems) {
        full();
        PositionedNode<?> header = new PositionedNode<>()
                .left(PanelCard.INSET).right(PanelCard.INSET).top(0).height(UiMetrics.BAR_HEIGHT)
                .rowGap(IconSlot.ROW_GAP);
        headerItems.accept(header);
        addChild(new RectNode().full().setFillResolver(UiTheme::panelFill));
        addChild(header);
        addChild(new RectNode().fullWidth().top(UiMetrics.BAR_HEIGHT).height(DIVIDER_HEIGHT).setFillResolver(UiTheme::divider));
    }
}

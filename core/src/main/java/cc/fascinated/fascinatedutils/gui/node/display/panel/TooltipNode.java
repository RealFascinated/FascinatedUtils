package cc.fascinated.fascinatedutils.gui.node.display.panel;

import cc.fascinated.fascinatedutils.gui.layout.node.PositionedNode;
import cc.fascinated.fascinatedutils.gui.render.AlumiteGuiRenderer;
import cc.fascinated.fascinatedutils.gui.theme.TextSize;
import cc.fascinated.fascinatedutils.gui.theme.UiMetrics;
import cc.fascinated.fascinatedutils.gui.theme.UiTheme;

import java.util.List;

/**
 * A raised, bordered bubble of small text that wraps once it reaches the maximum width.
 */
public class TooltipNode extends PositionedNode<TooltipNode> {
    private static final int PADDING_X = 7;
    private static final int PADDING_Y = 5;
    private static final int MAX_TEXT_WIDTH = 180;
    private static final int LINE_GAP = 1;
    private static final TextSize TEXT_SIZE = TextSize.SMALL;

    private String text = "";

    /**
     * Sets the text shown in the bubble.
     *
     * @param text the text to show; null is treated as empty
     * @return this node
     */
    public TooltipNode setText(String text) {
        String next = text == null ? "" : text;
        if (!next.equals(this.text)) {
            this.text = next;
            markLayoutDirty();
        }
        return this;
    }

    @Override
    protected int intrinsicWidth(AlumiteGuiRenderer renderFrame, int parentWidth) {
        int widest = 0;
        for (String line : lines(renderFrame)) {
            widest = Math.max(widest, renderFrame.measureTextWidth(line, false, TEXT_SIZE));
        }
        return widest + PADDING_X * 2;
    }

    @Override
    protected int intrinsicHeight(AlumiteGuiRenderer renderFrame, int parentHeight, int resolvedWidth) {
        return lines(renderFrame).size() * (renderFrame.fontHeight(TEXT_SIZE) + LINE_GAP) - LINE_GAP + PADDING_Y * 2;
    }

    @Override
    protected void renderSelf(AlumiteGuiRenderer renderFrame, float deltaSeconds) {
        UiTheme theme = renderFrame.theme();
        renderFrame.drawRoundedRectFrame(bounds().positionX(), bounds().positionY(), bounds().width(), bounds().height(), UiMetrics.RADIUS, theme.panelBorder(), theme.popupFill(), 1);
        int lineY = bounds().positionY() + PADDING_Y;
        for (String line : lines(renderFrame)) {
            renderFrame.drawText(line, bounds().positionX() + PADDING_X, lineY, theme.textPrimary(), false, false, TEXT_SIZE);
            lineY += renderFrame.fontHeight(TEXT_SIZE) + LINE_GAP;
        }
    }

    private List<String> lines(AlumiteGuiRenderer renderFrame) {
        return renderFrame.wrapLines(text, MAX_TEXT_WIDTH / TEXT_SIZE.getScale(), false, Integer.MAX_VALUE);
    }
}

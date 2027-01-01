package cc.fascinated.fascinatedutils.gui.toast;

import cc.fascinated.fascinatedutils.gui.node.display.RectNode;
import cc.fascinated.fascinatedutils.gui.render.AlumiteGuiRenderer;
import cc.fascinated.fascinatedutils.gui.theme.TextSize;
import cc.fascinated.fascinatedutils.gui.theme.UiMetrics;
import cc.fascinated.fascinatedutils.gui.theme.UiTheme;
import cc.fascinated.fascinatedutils.platform.input.key.PointerButton;

import java.util.List;

/**
 * The card of one {@link Toast}: a slim rounded glass bar with the subject's icon and a single line of message. The bar
 * hugs its text up to {@link #MAX_WIDTH}, and longer messages are cut with an ellipsis. Clicking the bar dismisses the
 * toast.
 */
public class ToastNode extends RectNode {

    static final int HEIGHT = 33;
    static final int MAX_WIDTH = 320;

    private static final int PADDING_LEFT = 11;
    private static final int PADDING_RIGHT = 13;
    private static final int ICON_SIZE = 16;
    private static final int GAP = 9;
    private static final TextSize TEXT_SIZE = TextSize.COMPACT;
    // Cut against body-size widths, which are never narrower than the compact text drawn in the same space
    private static final int MAX_TEXT_WIDTH = MAX_WIDTH - PADDING_LEFT - PADDING_RIGHT - ICON_SIZE - GAP;

    private final Toast toast;
    private final Runnable dismissAction;

    /**
     * Builds the card for a toast.
     *
     * @param toast         the toast to show
     * @param dismissAction runs when the card is clicked
     */
    public ToastNode(Toast toast, Runnable dismissAction) {
        this.toast = toast;
        this.dismissAction = dismissAction;
        setCornerRadius(UiMetrics.TOAST_RADIUS);
        setFillResolver(UiTheme::panelFill);
        setBorderResolver(UiTheme::panelBorder);
        setBackdrop(true);
    }

    @Override
    protected int intrinsicWidth(AlumiteGuiRenderer renderFrame, int parentWidth) {
        return PADDING_LEFT + ICON_SIZE + GAP + renderFrame.measureTextWidth(visibleMessage(renderFrame), false, TEXT_SIZE) + PADDING_RIGHT;
    }

    @Override
    protected int intrinsicHeight(AlumiteGuiRenderer renderFrame, int parentHeight, int resolvedWidth) {
        return HEIGHT;
    }

    @Override
    protected void renderSelf(AlumiteGuiRenderer renderFrame, float deltaSeconds) {
        super.renderSelf(renderFrame, deltaSeconds);
        int contentColor = renderFrame.theme().textPrimary();
        int iconX = bounds().positionX() + PADDING_LEFT;
        int iconY = bounds().positionY() + (HEIGHT - ICON_SIZE) / 2;
        renderFrame.drawTexture(toast.icon(), iconX, iconY, ICON_SIZE, ICON_SIZE, contentColor);
        int textY = bounds().positionY() + (HEIGHT - renderFrame.fontHeight(TEXT_SIZE)) / 2;
        renderFrame.drawText(visibleMessage(renderFrame), iconX + ICON_SIZE + GAP, textY, contentColor, false, false, TEXT_SIZE);
    }

    /**
     * Returns the message as it is drawn: one line, cut with an ellipsis when it is wider than the bar allows.
     *
     * @param renderFrame the active renderer, used to measure the text
     * @return the single visible line, empty when the toast has no message
     */
    private String visibleMessage(AlumiteGuiRenderer renderFrame) {
        List<String> lines = renderFrame.wrapLines(toast.message(), MAX_TEXT_WIDTH, false, 1);
        return lines.isEmpty() ? "" : lines.getFirst();
    }

    @Override
    public boolean hitTarget() {
        return true;
    }

    @Override
    public boolean onClick(float pointerX, float pointerY, PointerButton button) {
        dismissAction.run();
        return true;
    }
}

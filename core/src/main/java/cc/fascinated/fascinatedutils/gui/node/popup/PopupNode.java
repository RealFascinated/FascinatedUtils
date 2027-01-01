package cc.fascinated.fascinatedutils.gui.node.popup;

import cc.fascinated.fascinatedutils.platform.input.key.Key;
import cc.fascinated.fascinatedutils.platform.input.key.PointerButton;
import cc.fascinated.fascinatedutils.gui.core.input.UiEvent;
import cc.fascinated.fascinatedutils.gui.node.display.panel.CardNode;

import cc.fascinated.fascinatedutils.gui.node.display.RectNode;
import cc.fascinated.fascinatedutils.gui.node.display.text.TextNode;
import cc.fascinated.fascinatedutils.gui.theme.TextSize;
import cc.fascinated.fascinatedutils.gui.theme.UiMetrics;
import cc.fascinated.fascinatedutils.gui.theme.UiTheme;

import cc.fascinated.fascinatedutils.gui.layout.node.PositionedNode;
import cc.fascinated.fascinatedutils.gui.core.compose.UiNode;
import cc.fascinated.fascinatedutils.gui.render.AlumiteGuiRenderer;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.experimental.Accessors;

import java.util.function.Supplier;

/**
 * A modal glass panel centred over a dimmed backdrop. Children added with {@link #addChild} are laid out inside the panel,
 * relative to its top-left corner, and the panel is clamped to the available space. Pressing and releasing the
 * pointer outside the panel, or pressing Escape, dismisses the popup.
 *
 * @param <T> the concrete popup type, returned from fluent setters
 */
@Accessors(fluent = true)
public class PopupNode<T extends PopupNode<T>> extends PositionedNode<T> {

    /**
     * Inner padding of every popup.
     */
    protected static final int PADDING = 16;
    /**
     * Space under a popup's title.
     */
    protected static final int TITLE_GAP = UiMetrics.SPACE_SM;
    /**
     * Space between a popup's footer buttons.
     */
    protected static final int BUTTON_GAP = UiMetrics.SPACE_SM;

    private static final int DEFAULT_POPUP_WIDTH = 220;
    private static final int DEFAULT_POPUP_HEIGHT = 100;

    private Runnable onDismiss = () -> {};
    private int requestedWidth = DEFAULT_POPUP_WIDTH;
    private int requestedHeight = DEFAULT_POPUP_HEIGHT;
    @Getter(AccessLevel.PROTECTED)
    private int popupWidth;
    @Getter(AccessLevel.PROTECTED)
    private int popupHeight;
    @Getter(AccessLevel.PROTECTED)
    private int popupX;
    @Getter(AccessLevel.PROTECTED)
    private int popupY;
    private boolean pressStartedOutside;

    private final RectNode backdropNode = new RectNode();
    private final CardNode panelNode = new CardNode();

    public PopupNode() {
        full();
        backdropNode.full();
        backdropNode.setFillResolver(theme -> theme.popupBackdropFill());
        addChild(backdropNode);
        panelNode.full();
        panelNode.setFillResolver(UiTheme::panelFill);
        panelNode.setBorderResolver(UiTheme::panelBorder);
        panelNode.setCornerRadius(UiMetrics.PANEL_RADIUS);
        panelNode.setBackdrop(true);
        addChild(panelNode);
    }

    /**
     * Creates the heading every popup starts with: bold title-sized text, aligned left across its slot.
     *
     * @param titleSupplier supplies the heading text each frame
     * @return the heading node
     */
    protected static TextNode createTitle(Supplier<String> titleSupplier) {
        return new TextNode(titleSupplier).setBold(true).setTextSize(TextSize.TITLE).setTextAlign(0f, 0.5f).fullWidth();
    }

    public T setPopupWidth(int popupWidth) {
        requestedWidth = popupWidth;
        return self();
    }

    public T setPopupHeight(int popupHeight) {
        requestedHeight = popupHeight;
        return self();
    }

    public T setOnDismiss(Runnable onDismiss) {
        this.onDismiss = onDismiss == null ? () -> {} : onDismiss;
        return self();
    }

    @Override
    public boolean hitTarget() {
        return true;
    }

    @Override
    public boolean trapsFocus() {
        return true;
    }

    @Override
    protected void inheritState(UiNode previous) {
        super.inheritState(previous);
        pressStartedOutside = ((PopupNode<?>) previous).pressStartedOutside;
    }

    @Override
    public boolean onPointerPress(UiEvent.PointerPress event) {
        if (event.button() != PointerButton.LEFT) {
            return false;
        }
        pressStartedOutside = !isInPopup(event.pointerX(), event.pointerY());
        return true;
    }

    @Override
    public boolean onClick(float pointerX, float pointerY, PointerButton button) {
        boolean dismissed = button == PointerButton.LEFT && pressStartedOutside && !isInPopup(pointerX, pointerY);
        pressStartedOutside = false;
        if (dismissed) {
            onDismiss.run();
        }
        return dismissed;
    }

    @Override
    public boolean onKeyPress(UiEvent.KeyPress event) {
        if (event.key() == Key.ESCAPE) {
            onDismiss.run();
            return true;
        }
        return false;
    }

    /**
     * Sets the panel size through {@link #setPopupWidth} and {@link #setPopupHeight}. Called before every layout and
     * whenever layout inputs are checked, so it must be cheap, idempotent and must not change layout constraints of
     * other nodes.
     *
     * @param renderFrame     the active renderer, used to measure text
     * @param availableWidth  the width the popup may use
     * @param availableHeight the height the popup may use
     */
    protected void configurePopup(AlumiteGuiRenderer renderFrame, int availableWidth, int availableHeight) {
    }

    @Override
    protected boolean layoutInputsChanged(AlumiteGuiRenderer renderFrame) {
        int previousWidth = popupWidth;
        int previousHeight = popupHeight;
        sizePopup(renderFrame, bounds().width(), bounds().height());
        return super.layoutInputsChanged(renderFrame) || previousWidth != popupWidth || previousHeight != popupHeight;
    }

    private void sizePopup(AlumiteGuiRenderer renderFrame, int availableWidth, int availableHeight) {
        configurePopup(renderFrame, availableWidth, availableHeight);
        popupWidth = Math.max(1, Math.min(requestedWidth, availableWidth));
        popupHeight = Math.max(1, Math.min(requestedHeight, availableHeight));
    }

    @Override
    protected void arrangeChildren(AlumiteGuiRenderer renderFrame, int positionX, int positionY, int width, int height) {
        sizePopup(renderFrame, width, height);
        popupX = positionX + (width - popupWidth) / 2;
        popupY = positionY + (height - popupHeight) / 2;
        backdropNode.layout(renderFrame, positionX, positionY, width, height);
        panelNode.layout(renderFrame, popupX, popupY, popupWidth, popupHeight);
        arrangePopupChildren(renderFrame, popupX, popupY, popupWidth, popupHeight);
    }

    /**
     * Lays out the popup's content over the already placed panel. The default gives every child the whole panel
     * rectangle as its slot; override to place content explicitly.
     *
     * @param renderFrame the active renderer
     * @param panelX      the panel's left edge
     * @param panelY      the panel's top edge
     * @param panelWidth  the panel's width
     * @param panelHeight the panel's height
     */
    protected void arrangePopupChildren(AlumiteGuiRenderer renderFrame, int panelX, int panelY, int panelWidth, int panelHeight) {
        for (UiNode childNode : childrenView()) {
            if (childNode.visible() && childNode != backdropNode && childNode != panelNode) {
                childNode.layout(renderFrame, panelX, panelY, panelWidth, panelHeight);
            }
        }
    }

    @Override
    protected void onTranslated(int deltaX, int deltaY) {
        popupX += deltaX;
        popupY += deltaY;
    }

    protected boolean isInPopup(float pointerX, float pointerY) {
        return pointerX >= popupX && pointerX <= popupX + popupWidth
                && pointerY >= popupY && pointerY <= popupY + popupHeight;
    }
}

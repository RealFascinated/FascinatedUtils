package cc.fascinated.fascinatedutils.gui.node.display.panel;

import cc.fascinated.fascinatedutils.gui.layout.node.PositionedNode;
import cc.fascinated.fascinatedutils.gui.node.display.RectNode;
import cc.fascinated.fascinatedutils.gui.render.AlumiteGuiRenderer;
import cc.fascinated.fascinatedutils.gui.theme.UiMetrics;
import cc.fascinated.fascinatedutils.gui.theme.UiTheme;

import java.util.function.Consumer;
import java.util.function.ToIntFunction;

public class CardNode extends PositionedNode<CardNode> {

    private ToIntFunction<UiTheme> fillResolver = UiTheme::panelFill;
    private ToIntFunction<UiTheme> borderResolver = UiTheme::panelBorder;
    private int borderThickness = 1;
    private int cornerRadius = UiMetrics.RADIUS;
    private boolean backdrop;
    private PositionedNode<?> contentsNode;

    public CardNode setContents(Consumer<PositionedNode<?>> builder) {
        if (contentsNode == null) {
            contentsNode = new PositionedNode<>().full();
            addChild(contentsNode);
        }
        builder.accept(contentsNode);
        return this;
    }

    public CardNode setFillResolver(ToIntFunction<UiTheme> resolver) {
        fillResolver = resolver;
        return this;
    }

    public CardNode setBorderResolver(ToIntFunction<UiTheme> resolver) {
        borderResolver = resolver;
        return this;
    }

    /**
     * Sets the corner radius, {@link UiMetrics#RADIUS} by default.
     *
     * @param cornerRadius radius in UI pixels
     * @return this card
     */
    public CardNode setCornerRadius(int cornerRadius) {
        this.cornerRadius = cornerRadius;
        return this;
    }

    public CardNode setNoBorder() {
        borderResolver = null;
        return this;
    }

    /**
     * Turns on the blurred backdrop behind this card, drawn before its fill so a translucent fill reads as glass.
     *
     * @param enabled whether the card blurs what is behind it
     * @return this card
     */
    public CardNode setBackdrop(boolean enabled) {
        this.backdrop = enabled;
        return this;
    }

    @Override
    protected void renderSelf(AlumiteGuiRenderer renderFrame, float deltaSeconds) {
        UiTheme theme = renderFrame.theme();
        int posX = bounds().positionX();
        int posY = bounds().positionY();
        int width = bounds().width();
        int height = bounds().height();

        int fill = fillResolver != null ? fillResolver.applyAsInt(theme) : 0;
        int border = borderResolver != null ? borderResolver.applyAsInt(theme) : 0;
        if (backdrop) {
            renderFrame.drawBackdrop(posX, posY, width, height, cornerRadius);
        }
        RectNode.drawBox(renderFrame, posX, posY, width, height, cornerRadius, fill, border, borderThickness);
    }
}

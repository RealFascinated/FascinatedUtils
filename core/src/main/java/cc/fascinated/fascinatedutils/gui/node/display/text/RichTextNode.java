package cc.fascinated.fascinatedutils.gui.node.display.text;

import cc.fascinated.fascinatedutils.platform.gui.text.TextLine;
import cc.fascinated.fascinatedutils.gui.layout.node.PositionedNode;
import cc.fascinated.fascinatedutils.gui.render.AlumiteGuiRenderer;

/**
 * One line of rich text: a styled {@link TextLine} or a literal string. It is sized to the text and drawn
 * from its top-left corner, so a parent aligns it with the box constraints ({@code alignX}, {@code left}, ...).
 * Measurement and drawing go through the renderer's text caches, so rebuilding the node every frame stays cheap.
 */
public class RichTextNode extends PositionedNode<RichTextNode> {
    private static final int DEFAULT_COLOR_ARGB = 0xFFFFFFFF;

    private final TextLine line;
    private final String literal;
    private final boolean shadow;
    private int colorArgb = DEFAULT_COLOR_ARGB;

    private RichTextNode(TextLine line, String literal, boolean shadow) {
        this.line = line;
        this.literal = literal;
        this.shadow = shadow;
    }

    /**
     * Uses a line already prepared by the platform.
     *
     * @param line the prepared text to draw
     * @param shadow whether the text has a drop shadow
     * @return the text node
     */
    public static RichTextNode line(TextLine line, boolean shadow) {
        return new RichTextNode(line, null, shadow);
    }

    /**
     * Uses a literal string in the same font as prepared rich text.
     *
     * @param text the literal text to draw
     * @param shadow whether the text has a drop shadow
     * @return the text node
     */
    public static RichTextNode literal(String text, boolean shadow) {
        return new RichTextNode(null, text, shadow);
    }

    /**
     * Sets the base color of the text.
     *
     * @param colorArgb packed ARGB color
     * @return this node
     */
    public RichTextNode setColorArgb(int colorArgb) {
        this.colorArgb = colorArgb;
        return this;
    }

    @Override
    protected int intrinsicWidth(AlumiteGuiRenderer renderFrame, int parentWidth) {
        return literal != null ? renderFrame.measureRichLiteralWidth(literal) : renderFrame.measureTextWidth(line);
    }

    @Override
    protected int intrinsicHeight(AlumiteGuiRenderer renderFrame, int parentHeight, int resolvedWidth) {
        return renderFrame.fontHeight();
    }

    @Override
    protected void renderSelf(AlumiteGuiRenderer renderFrame, float deltaSeconds) {
        if (literal != null) {
            renderFrame.drawRichLiteral(literal, bounds().positionX(), bounds().positionY(), colorArgb, shadow);
        }
        else {
            renderFrame.drawTextLine(line, bounds().positionX(), bounds().positionY(), colorArgb, shadow);
        }
    }
}

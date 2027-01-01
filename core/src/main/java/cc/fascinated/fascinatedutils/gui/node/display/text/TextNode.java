package cc.fascinated.fascinatedutils.gui.node.display.text;

import cc.fascinated.fascinatedutils.gui.layout.node.PositionedNode;
import cc.fascinated.fascinatedutils.gui.render.AlumiteGuiRenderer;
import cc.fascinated.fascinatedutils.gui.theme.TextSize;
import cc.fascinated.fascinatedutils.gui.theme.UiTheme;

import java.util.function.Function;
import java.util.function.Supplier;

public class TextNode extends PositionedNode<TextNode> {
    private Supplier<String> textSupplier;
    private Integer colorOverrideArgb;
    private Function<UiTheme, Integer> colorResolver;
    private TextSize textSize = TextSize.BODY;
    private boolean bold;
    private float horizontalAlign = 0.5f;
    private float verticalAlign = 0.5f;

    public TextNode(Supplier<String> textSupplier) {
        this.textSupplier = textSupplier == null ? () -> "" : textSupplier;
    }

    public TextNode setColorArgb(int colorArgb) {
        this.colorOverrideArgb = colorArgb;
        this.colorResolver = null;
        return this;
    }

    public TextNode setColorResolver(Function<UiTheme, Integer> colorResolver) {
        this.colorResolver = colorResolver;
        this.colorOverrideArgb = null;
        return this;
    }

    public TextNode setBold(boolean bold) {
        this.bold = bold;
        markLayoutDirty();
        return this;
    }

    public TextNode setTextAlign(float horizontalAlign, float verticalAlign) {
        this.horizontalAlign = Math.clamp(horizontalAlign, 0f, 1f);
        this.verticalAlign = Math.clamp(verticalAlign, 0f, 1f);
        return this;
    }

    /**
     * Sets the size the text is drawn at, relative to body text.
     *
     * @param textSize the size; body size draws unscaled
     * @return this node
     */
    public TextNode setTextSize(TextSize textSize) {
        this.textSize = textSize;
        markLayoutDirty();
        return this;
    }

    @Override
    protected int intrinsicWidth(AlumiteGuiRenderer renderFrame, int parentWidth) {
        return renderFrame.measureTextWidth(currentText(), bold, textSize);
    }

    @Override
    protected int intrinsicHeight(AlumiteGuiRenderer renderFrame, int parentHeight, int resolvedWidth) {
        return renderFrame.fontHeight(textSize);
    }

    @Override
    protected void renderSelf(AlumiteGuiRenderer renderFrame, float deltaSeconds) {
        String text = currentText();
        if (text.isEmpty()) {
            return;
        }
        int textColor = colorResolver != null ? colorResolver.apply(renderFrame.theme())
                : colorOverrideArgb != null ? colorOverrideArgb
                : renderFrame.theme().textPrimary();
        int textWidth = renderFrame.measureTextWidth(text, bold, textSize);
        int textPositionX = bounds().positionX() + Math.round((bounds().width() - textWidth) * horizontalAlign);
        int textPositionY = bounds().positionY() + Math.round((bounds().height() - renderFrame.fontHeight(textSize)) * verticalAlign);
        renderFrame.drawText(text, textPositionX, textPositionY, textColor, false, bold, textSize);
    }

    private String currentText() {
        String text = textSupplier.get();
        return text == null ? "" : text;
    }
}

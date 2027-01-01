package cc.fascinated.fascinatedutils.renderer.text.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.util.FormattedCharSequence;

/**
 * Measures text with the vanilla {@link Font}. Shared by every version's text renderer so the measurement rules live in
 * one place; the drawing overloads stay per version because the draw context type differs between versions.
 */
public class VanillaFontMetrics {
    /**
     * Vanilla draws a glyph row starting at its {@code y}, with the baseline seven units below. One extra unit moves
     * that baseline to eight below the layout line top.
     */
    protected static final int LINE_TOP_TO_VANILLA_ORIGIN = 1;

    /**
     * Precomposed glyph run width.
     *
     * @param text visual-order character sequence
     * @return width in local units, at least one
     */
    public int width(FormattedCharSequence text) {
        return Math.max(1, font().width(text));
    }

    /**
     * Nominal line height of body text.
     *
     * @return height in local units
     */
    public int lineHeight() {
        return font().lineHeight;
    }

    /**
     * Returns the vanilla font of the running client.
     *
     * @return the client font used for measurement and drawing
     */
    protected final Font font() {
        return Minecraft.getInstance().font;
    }
}

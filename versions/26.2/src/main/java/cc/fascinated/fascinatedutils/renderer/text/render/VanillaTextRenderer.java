package cc.fascinated.fascinatedutils.renderer.text.render;

import cc.fascinated.fascinatedutils.platform.gui.text.MinecraftTextLine;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * Measures and draws GUI text with the vanilla {@link Font}. Text is positioned by its layout line top: the top of a
 * line box whose baseline sits eight units below. GUI text the atlas cannot draw is scaled up from this sequence so its
 * baseline lands on the atlas baseline.
 */
public class VanillaTextRenderer extends VanillaFontMetrics {
    /**
     * Draws a precomposed glyph run. The origin is rounded to whole units on both axes, like rectangles.
     *
     * @param graphics  draw context supplying pose and scissor
     * @param text      visual-order character sequence
     * @param positionX left origin in local units
     * @param lineTopY  layout line top in local units
     * @param colorArgb packed ARGB color
     * @param shadow    whether vanilla shadow is drawn
     */
    public void draw(GuiGraphicsExtractor graphics, FormattedCharSequence text, float positionX, float lineTopY, int colorArgb, boolean shadow) {
        graphics.text(font(), text, Math.round(positionX), Math.round(lineTopY) + LINE_TOP_TO_VANILLA_ORIGIN, colorArgb, shadow);
    }

    /**
     * Draws a text handle at the same rounded origin as the vanilla text path.
     *
     * @param graphics the current graphics extractor
     * @param text the native text handle
     * @param positionX the left origin in local units
     * @param lineTopY the layout line top in local units
     * @param colorArgb the glyph color with alpha applied
     * @param shadow whether to draw the vanilla shadow
     */
    public void draw(GuiGraphicsExtractor graphics, MinecraftTextLine text, float positionX, float lineTopY, int colorArgb, boolean shadow) {
        text.submit(graphics, Math.round(positionX), Math.round(lineTopY) + LINE_TOP_TO_VANILLA_ORIGIN, colorArgb, shadow);
    }

    /**
     * Draws rich text. The origin is rounded to whole units on both axes, like rectangles.
     *
     * @param graphics  draw context supplying pose and scissor
     * @param text      styled text
     * @param positionX left origin in local units
     * @param lineTopY  layout line top in local units
     * @param colorArgb packed ARGB color
     * @param shadow    whether vanilla shadow is drawn
     */
    public void draw(GuiGraphicsExtractor graphics, Component text, float positionX, float lineTopY, int colorArgb, boolean shadow) {
        graphics.text(font(), text, Math.round(positionX), Math.round(lineTopY) + LINE_TOP_TO_VANILLA_ORIGIN, colorArgb, shadow);
    }
}

package cc.fascinated.fascinatedutils.platform.gui.text;

import org.jspecify.annotations.Nullable;

/**
 * A laid-out line of styled text that can be cached and drawn by the platform.
 */
public interface TextLine {
    /**
     * Measures the laid-out line's advance width. The advance is not clamped: a line whose glyphs are drawn with negative
     * advances, as server-framed sidebars do, reports a zero or negative width.
     *
     * @return the width in GUI units
     */
    int width();

    /**
     * Reads the text without styling.
     *
     * @return the plain text of the line
     */
    String plain();

    /**
     * Measures the rectangle the drawn glyphs cover, which can lie outside the advance box.
     *
     * @return the glyph rectangle relative to the line origin, or null when the line draws no glyphs
     */
    @Nullable InkBounds inkBounds();

    /**
     * The rectangle covered by drawn glyphs, relative to the line origin. Edges are in GUI units with the right and bottom
     * edges exclusive.
     *
     * @param left   the left edge, negative when glyphs are drawn left of the origin
     * @param top    the top edge
     * @param right  the right edge
     * @param bottom the bottom edge
     */
    record InkBounds(int left, int top, int right, int bottom) {
    }
}

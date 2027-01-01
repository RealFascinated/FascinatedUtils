package cc.fascinated.fascinatedutils.gui.node.hud;

import cc.fascinated.fascinatedutils.gui.layout.constraint.MeasuredSize;
import cc.fascinated.fascinatedutils.platform.gui.text.TextLine;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SidebarNodeTest {
    private static final int LINE_HEIGHT = 9;

    /**
     * A server-framed line: its glyphs are drawn left of the origin, and its advance is negative.
     */
    @Test
    void negativeAdvanceSidebarIsSizedToItsDrawnGlyphs() {
        FakeLine framedLine = new FakeLine(-8, new TextLine.InkBounds(-129, 0, -5, 8));
        SidebarNode node = new SidebarNode(framedLine, List.of(new SidebarNode.Row(framedLine, null)), framedLine, LINE_HEIGHT, false);

        MeasuredSize size = node.measure(null, 8192, 8192);

        assertEquals(-8, node.advanceWidth());
        assertEquals(129, size.width());
        assertEquals(2 * LINE_HEIGHT, size.height());
    }

    /**
     * A normal line keeps its advance box, since its glyphs sit inside it.
     */
    @Test
    void normalSidebarKeepsItsAdvanceBox() {
        FakeLine normalLine = new FakeLine(40, new TextLine.InkBounds(0, 0, 39, 8));
        SidebarNode node = new SidebarNode(normalLine, List.of(new SidebarNode.Row(normalLine, null)), normalLine, LINE_HEIGHT, false);

        MeasuredSize size = node.measure(null, 8192, 8192);

        assertEquals(40, node.advanceWidth());
        assertEquals(40, size.width());
        assertEquals(2 * LINE_HEIGHT, size.height());
    }

    /**
     * A line with a fixed advance and glyph bounds, standing in for a prepared platform line.
     *
     * @param advance the advance width in GUI units, possibly negative
     * @param ink     the glyph rectangle relative to the origin, or null for no glyphs
     */
    private record FakeLine(int advance, TextLine.InkBounds ink) implements TextLine {
        /**
         * @return the fixed advance width
         */
        @Override
        public int width() {
            return advance;
        }

        /**
         * @return an empty string, since the layout only reads widths and glyph bounds
         */
        @Override
        public String plain() {
            return "";
        }

        /**
         * @return the fixed glyph rectangle
         */
        @Override
        public InkBounds inkBounds() {
            return ink;
        }
    }
}

package cc.fascinated.fascinatedutils.gui.node.hud;

import cc.fascinated.fascinatedutils.gui.core.compose.UiNode;
import cc.fascinated.fascinatedutils.gui.layout.constraint.MeasuredSize;
import cc.fascinated.fascinatedutils.gui.render.AlumiteGuiRenderer;
import cc.fascinated.fascinatedutils.platform.gui.text.TextLine;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * A scoreboard sidebar: a centered title over rows of a left-aligned name and a right-aligned score. Lines are placed
 * the way vanilla's sidebar places them, from their unclamped advance widths, with the score's right edge on the widest
 * advance. The node is sized to the union of each line's advance box and its drawn glyphs, because server-framed
 * sidebars draw their frame with negative-advance glyphs that lie outside the advance box. Lines are drawn relative to
 * that union, so glyphs left of the layout origin still sit inside the node and are not culled.
 */
public class SidebarNode extends UiNode {
    private static final int TEXT_COLOR_ARGB = 0xFFFFFFFF;

    private final List<Placement> placements = new ArrayList<>();
    private final boolean shadow;
    private final int advanceWidth;
    private final MeasuredSize size;

    /**
     * Lays out the sidebar. Everything is computed here, so the panel can read {@link #advanceWidth()} before the node is
     * measured.
     *
     * @param title          the sidebar title, centered above the rows
     * @param rows           the rows top to bottom, already filtered and limited
     * @param separator      the gap between a name and its score, used only when the score has a positive advance
     * @param lineHeight     the vertical distance between consecutive lines in GUI units
     * @param shadow         whether the text has a drop shadow
     */
    public SidebarNode(TextLine title, List<Row> rows, TextLine separator, int lineHeight, boolean shadow) {
        this.shadow = shadow;
        int separatorWidth = separator.width();
        int widest = title.width();
        for (Row row : rows) {
            widest = Math.max(widest, row.advanceWidth(separatorWidth));
        }
        this.advanceWidth = widest;

        List<Placement> advancePlacements = new ArrayList<>();
        advancePlacements.add(new Placement(title, (widest - title.width()) / 2, 0));
        int rowY = lineHeight;
        for (Row row : rows) {
            advancePlacements.add(new Placement(row.name(), 0, rowY));
            if (row.score() != null) {
                advancePlacements.add(new Placement(row.score(), widest - row.score().width(), rowY));
            }
            rowY += lineHeight;
        }

        Box extent = null;
        for (Placement placement : advancePlacements) {
            Box lineBox = placement.box(lineHeight);
            extent = extent == null ? lineBox : extent.union(lineBox);
        }
        if (extent == null) {
            this.size = new MeasuredSize(0, 0);
            return;
        }
        for (Placement placement : advancePlacements) {
            placements.add(placement.relativeTo(extent.left(), extent.top()));
        }
        this.size = new MeasuredSize(extent.right() - extent.left(), extent.bottom() - extent.top());
    }

    /**
     * The widest advance of the sidebar's lines in GUI units, unclamped. Zero or negative when every line is drawn with
     * negative-advance glyphs, which marks a server-framed sidebar.
     *
     * @return the advance width of the widest line
     */
    public int advanceWidth() {
        return advanceWidth;
    }

    @Override
    protected MeasuredSize doMeasure(AlumiteGuiRenderer renderFrame, int maxWidth, int maxHeight) {
        return size;
    }

    @Override
    protected void renderSelf(AlumiteGuiRenderer renderFrame, float deltaSeconds) {
        int originX = bounds().positionX();
        int originY = bounds().positionY();
        for (Placement placement : placements) {
            renderFrame.drawTextLine(placement.line(), originX + placement.x(), originY + placement.y(), TEXT_COLOR_ARGB, shadow);
        }
    }

    /**
     * The lines of a sidebar's rows, with the score absent when it is hidden or empty.
     *
     * @param name  the name on the left edge
     * @param score the score on the right edge, or null for a row without one
     */
    public record Row(TextLine name, @Nullable TextLine score) {

        /**
         * The row's advance width. The separator counts only when the score has a positive advance, as vanilla's sidebar
         * does, so a score drawn with negative-advance glyphs does not add a gap.
         *
         * @param separatorWidth the width of the gap between name and score
         * @return the advance width of the whole row
         */
        int advanceWidth(int separatorWidth) {
            if (score == null || score.width() <= 0) {
                return name.width();
            }
            return name.width() + separatorWidth + score.width();
        }
    }

    /**
     * A line and its origin relative to the sidebar's top-left corner.
     *
     * @param line the text to draw
     * @param x    the origin on the horizontal axis
     * @param y    the origin on the vertical axis
     */
    record Placement(TextLine line, int x, int y) {

        /**
         * The box of the line's advance, spanning its origin to the far side of its advance. A negative advance extends to
         * the left of the origin, so the box is normalized.
         *
         * @param lineHeight the height of the line in GUI units
         * @return the advance box
         */
        Box box(int lineHeight) {
            int advance = line.width();
            Box advanceBox = new Box(Math.min(x, x + advance), y, Math.max(x, x + advance), y + lineHeight);
            TextLine.InkBounds ink = line.inkBounds();
            if (ink == null) {
                return advanceBox;
            }
            return advanceBox.union(new Box(x + ink.left(), y + ink.top(), x + ink.right(), y + ink.bottom()));
        }

        /**
         * Moves the origin so the given point becomes the sidebar's top-left corner.
         *
         * @param originX the corner's horizontal position in this placement's coordinates
         * @param originY the corner's vertical position in this placement's coordinates
         * @return the same line with its origin relative to the corner
         */
        Placement relativeTo(int originX, int originY) {
            return new Placement(line, x - originX, y - originY);
        }
    }

    /**
     * A rectangle with exclusive right and bottom edges, in GUI units.
     *
     * @param left   the left edge
     * @param top    the top edge
     * @param right  the right edge
     * @param bottom the bottom edge
     */
    private record Box(int left, int top, int right, int bottom) {

        /**
         * The smallest box that contains both boxes.
         *
         * @param other the box to include
         * @return the combined box
         */
        Box union(Box other) {
            return new Box(Math.min(left, other.left()), Math.min(top, other.top()), Math.max(right, other.right()), Math.max(bottom, other.bottom()));
        }
    }
}

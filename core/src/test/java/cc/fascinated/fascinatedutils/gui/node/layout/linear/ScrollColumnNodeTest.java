package cc.fascinated.fascinatedutils.gui.node.layout.linear;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pins the scroll column's offset clamp: three 60px rows in a 50px viewport can scroll 130px at most.
 */
class ScrollColumnNodeTest {
    private static final int VIEWPORT_HEIGHT = 50;
    private static final int ROW_HEIGHT = 60;
    private static final int ROW_COUNT = 3;
    private static final int MAX_SCROLL_OFFSET = ROW_HEIGHT * ROW_COUNT - VIEWPORT_HEIGHT;

    @Test
    void scrollingPastTheEndStopsAtTheLastOffset() {
        ScrollColumnNode column = createLaidOutColumn();
        assertEquals(MAX_SCROLL_OFFSET, column.maxScrollOffset());

        assertTrue(column.onPointerScroll(0f, 0f, -1000f));

        assertFalse(column.onPointerScroll(0f, 0f, -1000f));
    }

    @Test
    void scrollingPastTheTopStopsAtZero() {
        ScrollColumnNode column = createLaidOutColumn();
        column.onPointerScroll(0f, 0f, -1000f);

        assertTrue(column.onPointerScroll(0f, 0f, 1000f));

        assertFalse(column.onPointerScroll(0f, 0f, 1000f));
    }

    @Test
    void contentThatFitsCannotScroll() {
        ScrollColumnNode column = new ScrollColumnNode();
        column.addChild(new ColumnNode(0).height(10));
        column.arrange(null, 0, 0, 100, VIEWPORT_HEIGHT);

        assertEquals(0, column.maxScrollOffset());
        assertFalse(column.onPointerScroll(0f, 0f, -1000f));
    }

    private static ScrollColumnNode createLaidOutColumn() {
        ScrollColumnNode column = new ScrollColumnNode();
        for (int row = 0; row < ROW_COUNT; row++) {
            column.addChild(new ColumnNode(0).height(ROW_HEIGHT));
        }
        column.arrange(null, 0, 0, 100, VIEWPORT_HEIGHT);
        return column;
    }
}

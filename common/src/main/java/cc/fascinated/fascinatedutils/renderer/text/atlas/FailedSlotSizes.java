package cc.fascinated.fascinatedutils.renderer.text.atlas;

import java.util.Arrays;

/**
 * The slot sizes that no longer fit under one node of a texture atlas tree. Space in such a tree is never freed and a
 * free node takes any size up to its own, so once a size fails, every size at least as wide and as high fails too. This
 * saves walking all nodes of a full font sheet for each new glyph, without changing where a glyph is placed.
 */
public class FailedSlotSizes {
    /**
     * Fonts mix low bitmap glyphs with tall, narrow ones, and neither size covers the other, so one size isn't enough.
     */
    private static final int REMEMBERED_SIZES = 3;

    private final int[] widths = new int[REMEMBERED_SIZES];
    private final int[] heights = new int[REMEMBERED_SIZES];

    /**
     * Creates a record that rules out no size yet.
     */
    public FailedSlotSizes() {
        Arrays.fill(widths, Integer.MAX_VALUE);
        Arrays.fill(heights, Integer.MAX_VALUE);
    }

    /**
     * Returns whether a slot is known not to fit.
     *
     * @param width the width of the slot
     * @param height the height of the slot
     * @return true when a slot no larger than this one has already failed
     */
    public boolean rulesOut(int width, int height) {
        for (int index = 0; index < REMEMBERED_SIZES; index++) {
            if (width >= widths[index] && height >= heights[index]) {
                return true;
            }
        }
        return false;
    }

    /**
     * Remembers a slot size that didn't fit. It only replaces a size it covers, so no knowledge is lost.
     *
     * @param width the width of the slot
     * @param height the height of the slot
     */
    public void remember(int width, int height) {
        for (int index = 0; index < REMEMBERED_SIZES; index++) {
            if (width <= widths[index] && height <= heights[index]) {
                widths[index] = width;
                heights[index] = height;
                return;
            }
        }
    }
}

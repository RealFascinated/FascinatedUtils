package cc.fascinated.fascinatedutils.gui.node.layout.linear;

import cc.fascinated.fascinatedutils.platform.input.key.PointerButton;
import cc.fascinated.fascinatedutils.gui.core.input.UiEvent;
import cc.fascinated.fascinatedutils.gui.core.compose.UiComposeContext;
import cc.fascinated.fascinatedutils.gui.core.compose.UiNode;
import cc.fascinated.fascinatedutils.gui.core.state.UiScrollState;
import cc.fascinated.fascinatedutils.gui.layout.constraint.Axis;
import cc.fascinated.fascinatedutils.gui.layout.constraint.AxisConstraints;
import cc.fascinated.fascinatedutils.gui.layout.constraint.MeasuredSize;
import cc.fascinated.fascinatedutils.gui.render.AlumiteGuiRenderer;
import lombok.Getter;
import lombok.experimental.Accessors;

import java.util.ArrayList;
import java.util.List;

@Accessors(fluent = true)
public class ScrollColumnNode extends UiNode {
    private static final int SCROLLBAR_WIDTH = 3;
    private static final int SCROLLBAR_HOVER_WIDTH = 6;
    private static final int FOCUS_REVEAL_MARGIN = 4;
    private static final float PAGE_SCROLL_FRACTION = 0.9f;
    private static final int SCROLLBAR_LEFT_MARGIN = 4;
    private static final int SCROLLBAR_RIGHT_MARGIN = 2;
    private static final int SCROLLBAR_VERTICAL_PADDING = 2;
    private static final int SCROLLBAR_MIN_THUMB_HEIGHT = 16;
    private static final float WHEEL_PIXELS_PER_NOTCH = 28f;
    private static final float SMOOTHING_RATE = 18f;
    private static final float MAX_FRAME_SECONDS = 0.05f;
    /**
     * Width a column keeps free at its right edge for the scrollbar. Controls beside a column that always reserves it
     * use the same inset to share its content's right edge.
     */
    public static final int SCROLLBAR_RESERVE = SCROLLBAR_LEFT_MARGIN + SCROLLBAR_WIDTH + SCROLLBAR_RIGHT_MARGIN;

    private final List<UiNode> visibleChildrenScratch = new ArrayList<>();
    private int gap;
    private int contentBottomPadding;
    @Getter
    private int scrollOffset;
    private float visualOffset;
    private int lastLayoutMicros;
    private float wheelRemainder;
    private int contentHeight;
    private boolean reservesScrollbar;
    private boolean alwaysReservesScrollbar;
    private String scrollPersistKey;
    private UiScrollState scrollPersistState;

    private boolean scrollbarDragging;
    private boolean scrollbarHovered;
    private float scrollbarDragStartY;
    private int scrollbarDragStartOffset;

    public ScrollColumnNode setGap(int gap) {
        this.gap = Math.max(0, gap);
        markLayoutDirty();
        return this;
    }

    /**
     * Sets the space kept below the last child, which counts toward the scrollable height. Once the list is scrolled to
     * its end, the last child sits this far above the bottom edge of the viewport.
     *
     * @param contentBottomPadding the space in pixels
     * @return this node
     */
    public ScrollColumnNode setContentBottomPadding(int contentBottomPadding) {
        this.contentBottomPadding = Math.max(0, contentBottomPadding);
        markLayoutDirty();
        return this;
    }

    /**
     * Keeps the scrollbar space free even when the content fits, so the content never changes width or right edge.
     *
     * @return this node
     */
    public ScrollColumnNode alwaysReserveScrollbar() {
        this.alwaysReservesScrollbar = true;
        markLayoutDirty();
        return this;
    }

    /**
     * Sets the offset a newly shown column starts at, such as the one that brings the selected row into view. A column
     * that replaces an earlier one on recompose keeps the earlier offset. The offset is limited to the content on layout.
     *
     * @param initialOffset the offset in pixels
     * @return this node
     */
    public ScrollColumnNode startScrolledTo(int initialOffset) {
        this.scrollOffset = Math.max(0, initialOffset);
        this.visualOffset = scrollOffset;
        markLayoutDirty();
        return this;
    }

    public int maxScrollOffset() {
        return Math.max(0, contentHeight - bounds().height());
    }

    /**
     * Opts this scroll column into automatic scroll-position persistence across recomposes. The
     * given {@code key} must be unique within the screen. Once the tree is composed the offset is restored from the
     * host's remembered scroll state and written back whenever it changes.
     *
     * @param key the persistence key, unique within the screen
     * @return this node
     */
    public ScrollColumnNode persistScroll(String key) {
        this.scrollPersistKey = key;
        return this;
    }

    @Override
    protected void onComposed(UiComposeContext context) {
        if (scrollPersistKey == null) {
            return;
        }
        scrollPersistState = context.scrollState(scrollPersistKey);
        if (scrollPersistState.isInitialized()) {
            scrollOffset = Math.max(0, scrollPersistState.getOffset());
            visualOffset = scrollPersistState.getVisualOffset();
            lastLayoutMicros = scrollPersistState.getLastLayoutMicros();
        }
    }

    @Override
    protected void inheritState(UiNode previous) {
        ScrollColumnNode previousColumn = (ScrollColumnNode) previous;
        scrollOffset = previousColumn.scrollOffset;
        visualOffset = previousColumn.visualOffset;
        lastLayoutMicros = previousColumn.lastLayoutMicros;
        wheelRemainder = previousColumn.wheelRemainder;
        contentHeight = previousColumn.contentHeight;
        reservesScrollbar = previousColumn.reservesScrollbar;
        scrollbarHovered = previousColumn.scrollbarHovered;
        scrollbarDragging = previousColumn.scrollbarDragging;
        scrollbarDragStartY = previousColumn.scrollbarDragStartY;
        scrollbarDragStartOffset = previousColumn.scrollbarDragStartOffset;
    }

    @Override
    public boolean clipChildren() {
        return true;
    }

    @Override
    public boolean hitTarget() {
        return true;
    }

    @Override
    public boolean onPointerScroll(float pointerX, float pointerY, float delta) {
        // Small deltas (smooth-scroll wheels, trackpads) accumulate until they amount to a whole pixel.
        float pending = wheelRemainder + delta * WHEEL_PIXELS_PER_NOTCH;
        int wholePixels = (int) pending;
        wheelRemainder = pending - wholePixels;
        if (!scrollTo(scrollOffset - wholePixels)) {
            wheelRemainder = 0f;
            return false;
        }
        return true;
    }

    @Override
    public boolean onKeyPress(UiEvent.KeyPress event) {
        int viewportHeight = bounds().height();
        int pageDistance = Math.max(1, Math.round(viewportHeight * PAGE_SCROLL_FRACTION));
        int targetOffset;
        switch (event.key()) {
            case PAGE_UP -> targetOffset = scrollOffset - pageDistance;
            case PAGE_DOWN -> targetOffset = scrollOffset + pageDistance;
            case HOME -> targetOffset = 0;
            case END -> targetOffset = maxScrollOffset();
            default -> {
                return false;
            }
        }
        return scrollTo(targetOffset);
    }

    @Override
    public void revealDescendant(UiNode descendant) {
        int viewportTop = bounds().positionY();
        int viewportBottom = bounds().bottom();
        int descendantTop = descendant.bounds().positionY();
        int descendantBottom = descendant.bounds().bottom();
        if (descendantTop < viewportTop + FOCUS_REVEAL_MARGIN) {
            scrollTo(scrollOffset - (viewportTop + FOCUS_REVEAL_MARGIN - descendantTop));
        }
        else if (descendantBottom > viewportBottom - FOCUS_REVEAL_MARGIN) {
            scrollTo(scrollOffset + (descendantBottom - (viewportBottom - FOCUS_REVEAL_MARGIN)));
        }
    }

    private boolean scrollTo(int targetOffset) {
        int clampedOffset = Math.clamp(targetOffset, 0, maxScrollOffset());
        if (clampedOffset == scrollOffset) {
            return false;
        }
        updateScrollOffset(clampedOffset);
        return true;
    }

    @Override
    public void onPointerLeave(float pointerX, float pointerY) {
        scrollbarHovered = false;
        super.onPointerLeave(pointerX, pointerY);
    }

    @Override
    public void render(AlumiteGuiRenderer renderFrame, float deltaSeconds) {
        super.render(renderFrame, deltaSeconds);
        if (visible() && inViewport() && maxScrollOffset() > 0) {
            renderScrollbar(renderFrame);
        }
    }

    private void renderScrollbar(AlumiteGuiRenderer renderFrame) {
        boolean emphasised = scrollbarHovered || scrollbarDragging;
        int barWidth = emphasised ? SCROLLBAR_HOVER_WIDTH : SCROLLBAR_WIDTH;
        int trackX = bounds().right() - barWidth - SCROLLBAR_RIGHT_MARGIN;
        int trackY = bounds().positionY() + SCROLLBAR_VERTICAL_PADDING;
        int trackH = scrollbarTrackHeight(bounds().height());

        renderFrame.drawRoundedRect(trackX, trackY, barWidth, trackH, barWidth / 2f, renderFrame.theme().scrollbarTrack());

        int thumbH = thumbHeight(trackH, bounds().height());
        int thumbY = trackY + thumbOffset(trackH, thumbH);
        int thumbColor = scrollbarDragging ? renderFrame.theme().accent()
                : scrollbarHovered ? renderFrame.theme().textMuted() : renderFrame.theme().scrollbarThumb();
        renderFrame.drawRoundedRect(trackX, thumbY, barWidth, thumbH, barWidth / 2f, thumbColor);
    }

    private int thumbHeight(int trackH, int viewportH) {
        return Math.max(SCROLLBAR_MIN_THUMB_HEIGHT, Math.round((float) viewportH / contentHeight * trackH));
    }

    private int thumbOffset(int trackH, int thumbH) {
        int trackRange = trackH - thumbH;
        int maxScroll = maxScrollOffset();
        return maxScroll > 0 ? Math.round(visualOffset / maxScroll * trackRange) : 0;
    }

    private boolean isOverTrack(float pointerX) {
        return maxScrollOffset() > 0 && pointerX >= bounds().right() - SCROLLBAR_HOVER_WIDTH - SCROLLBAR_RIGHT_MARGIN && pointerX <= bounds().right();
    }

    private boolean isOverThumb(float pointerX, float pointerY) {
        if (!isOverTrack(pointerX)) {
            return false;
        }
        int trackY = bounds().positionY() + SCROLLBAR_VERTICAL_PADDING;
        int trackH = scrollbarTrackHeight(bounds().height());
        int thumbH = thumbHeight(trackH, bounds().height());
        int thumbY = trackY + thumbOffset(trackH, thumbH);
        return pointerY >= thumbY && pointerY <= thumbY + thumbH;
    }

    @Override
    public boolean onPointerPress(UiEvent.PointerPress event) {
        if (event.button() == PointerButton.LEFT && isOverThumb(event.pointerX(), event.pointerY())) {
            scrollbarDragging = true;
            scrollbarDragStartY = event.pointerY();
            scrollbarDragStartOffset = scrollOffset;
            return true;
        }
        if (event.button() == PointerButton.LEFT && isOverTrack(event.pointerX())) {
            int pageDistance = Math.max(1, Math.round(bounds().height() * PAGE_SCROLL_FRACTION));
            int trackY = bounds().positionY() + SCROLLBAR_VERTICAL_PADDING;
            int trackH = scrollbarTrackHeight(bounds().height());
            int thumbY = trackY + thumbOffset(trackH, thumbHeight(trackH, bounds().height()));
            scrollTo(event.pointerY() < thumbY ? scrollOffset - pageDistance : scrollOffset + pageDistance);
            return true;
        }
        return false;
    }

    @Override
    public boolean onPointerMove(float pointerX, float pointerY) {
        scrollbarHovered = isOverTrack(pointerX);
        if (!scrollbarDragging) {
            return false;
        }
        int trackH = scrollbarTrackHeight(bounds().height());
        int thumbH = thumbHeight(trackH, bounds().height());
        int trackRange = trackH - thumbH;
        if (trackRange <= 0) {
            return true;
        }
        float dragDelta = pointerY - scrollbarDragStartY;
        scrollTo(scrollbarDragStartOffset + Math.round(dragDelta / trackRange * maxScrollOffset()));
        visualOffset = scrollOffset;
        return true;
    }

    @Override
    public boolean onPointerRelease(float pointerX, float pointerY, PointerButton button) {
        if (!scrollbarDragging) {
            return false;
        }
        scrollbarDragging = false;
        return true;
    }

    @Override
    protected boolean layoutInputsChanged(AlumiteGuiRenderer renderFrame) {
        // The displayed offset eases toward the target over several frames.
        return super.layoutInputsChanged(renderFrame) || visualOffset != scrollOffset;
    }

    @Override
    protected void arrangeChildren(AlumiteGuiRenderer renderFrame, int positionX, int positionY, int width, int height) {
        visibleChildrenScratch.clear();
        for (UiNode childNode : childrenView()) {
            if (childNode.visible()) {
                visibleChildrenScratch.add(childNode);
            }
        }
        if (visibleChildrenScratch.isEmpty()) {
            contentHeight = 0;
            updateScrollOffset(0, false);
            visualOffset = 0f;
            reservesScrollbar = false;
            return;
        }

        // Unless always reserved, scrollbar space is taken only when content overflows. The previous frame's answer is
        // the first guess, so a stable column measures its children once.
        boolean reserve = alwaysReservesScrollbar || reservesScrollbar;
        int contentWidth = reserve ? width - SCROLLBAR_RESERVE : width;
        contentHeight = measureContentHeight(renderFrame, contentWidth, height);
        reservesScrollbar = contentHeight > height;
        if (!alwaysReservesScrollbar && reservesScrollbar != reserve) {
            contentWidth = reservesScrollbar ? width - SCROLLBAR_RESERVE : width;
            contentHeight = measureContentHeight(renderFrame, contentWidth, height);
        }

        int maxScroll = Math.max(0, contentHeight - height);
        if (scrollOffset > maxScroll) {
            updateScrollOffset(maxScroll, false);
        }

        advanceVisualOffset(maxScroll);
        float cursorY = positionY - Math.round(visualOffset);
        for (UiNode childNode : visibleChildrenScratch) {
            MeasuredSize childSize = childNode.measure(renderFrame, contentWidth, height);
            cursorY += childNode.leadingMargin(Axis.VERTICAL, height);
            long horizontalBox = childNode.resolveBox(Axis.HORIZONTAL, positionX, contentWidth, childSize.width());
            childNode.arrange(renderFrame, AxisConstraints.boxStart(horizontalBox), Math.round(cursorY), AxisConstraints.boxSize(horizontalBox), childSize.height());
            cursorY += childSize.height() + childNode.trailingMargin(Axis.VERTICAL, height) + gap;
        }
    }

    private int measureContentHeight(AlumiteGuiRenderer renderFrame, int contentWidth, int height) {
        int total = gap * Math.max(0, visibleChildrenScratch.size() - 1) + contentBottomPadding;
        for (UiNode childNode : visibleChildrenScratch) {
            total += childNode.leadingMargin(Axis.VERTICAL, height) + Math.max(0, childNode.measure(renderFrame, contentWidth, height).height()) + childNode.trailingMargin(Axis.VERTICAL, height);
        }
        return total;
    }

    /**
     * Height of the scrollbar track inside the viewport. The track stops above the bottom padding, so a list that runs to
     * the window's bottom edge never draws its scrollbar onto the rounded corner.
     *
     * @param viewportHeight the viewport height in pixels
     * @return the track height in pixels
     */
    private int scrollbarTrackHeight(int viewportHeight) {
        return viewportHeight - 2 * SCROLLBAR_VERTICAL_PADDING - contentBottomPadding;
    }

    /**
     * Eases the displayed offset toward the target offset using frame-time based exponential smoothing, so wheel
     * scrolling glides instead of jumping. Snaps once within half a pixel.
     *
     * @param maxScroll the largest valid offset for the current content
     */
    private void advanceVisualOffset(int maxScroll) {
        int nowMicros = currentMicros();
        float frameSeconds = Math.clamp((nowMicros - lastLayoutMicros) / 1_000_000f, 0f, MAX_FRAME_SECONDS);
        lastLayoutMicros = nowMicros;
        visualOffset = Math.clamp(visualOffset, 0f, maxScroll);
        float distance = scrollOffset - visualOffset;
        if (scrollbarDragging || Math.abs(distance) < 0.5f) {
            visualOffset = scrollOffset;
        } else {
            visualOffset += distance * (1f - (float) Math.exp(-SMOOTHING_RATE * frameSeconds));
        }
        if (scrollPersistState != null) {
            scrollPersistState.setVisualOffset(visualOffset);
            scrollPersistState.setLastLayoutMicros(lastLayoutMicros);
        }
    }

    private static int currentMicros() {
        return (int) (System.nanoTime() / 1000L);
    }

    private void updateScrollOffset(int nextOffset) {
        updateScrollOffset(nextOffset, true);
    }

    private void updateScrollOffset(int nextOffset, boolean relayout) {
        if (scrollOffset == nextOffset) {
            return;
        }
        if (visualOffset == scrollOffset) {
            // A resting column is not laid out, so without this the first frame would count the whole rest and jump.
            lastLayoutMicros = currentMicros();
        }
        scrollOffset = nextOffset;
        if (relayout) {
            markLayoutDirty();
        }
        if (scrollPersistState != null) {
            scrollPersistState.setOffset(scrollOffset);
            scrollPersistState.setLastLayoutMicros(lastLayoutMicros);
            scrollPersistState.setInitialized(true);
        }
    }
}

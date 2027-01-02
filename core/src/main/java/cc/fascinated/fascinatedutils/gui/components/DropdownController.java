package cc.fascinated.fascinatedutils.gui.components;

import cc.fascinated.fascinatedutils.common.setting.impl.EnumSetting;
import cc.fascinated.fascinatedutils.gui.core.compose.UiNode;
import cc.fascinated.fascinatedutils.gui.core.geometry.UiBounds;
import cc.fascinated.fascinatedutils.gui.core.input.UiEvent;
import cc.fascinated.fascinatedutils.gui.core.state.UiState;
import cc.fascinated.fascinatedutils.gui.core.state.UiStateStore;
import cc.fascinated.fascinatedutils.gui.layout.node.PositionedNode;
import cc.fascinated.fascinatedutils.gui.node.control.ButtonNode;
import cc.fascinated.fascinatedutils.gui.node.control.DropdownMenuNode;
import cc.fascinated.fascinatedutils.gui.theme.UiMetrics;
import org.jspecify.annotations.Nullable;

import java.util.function.IntFunction;

/**
 * Opens and closes the dropdown list of one screen. The list is added to the screen's root rather than to the control
 * that opened it, so a scrolling settings column never clips it. Opening captures the control's position, and the list
 * ends at the control's right edge. It opens below the control when it fits there, otherwise on whichever side has
 * more room, and shows only as many rows as that side fits. A press or scroll outside the list, or a change of window
 * size, closes it.
 */
public class DropdownController {

    /**
     * Gap between a control and the list that opens from it.
     */
    private static final int ANCHOR_GAP = UiMetrics.SPACE_XS;
    /**
     * Space kept between the list and the screen edge on every side.
     */
    private static final int SCREEN_MARGIN = UiMetrics.SPACE_SM;
    private final UiStateStore stateStore;
    private final String stateKey;
    private @Nullable Open openList;
    private @Nullable ScreenSize openedScreenSize;

    /**
     * Creates a controller whose open flag lives in a screen's state store.
     *
     * @param stateStore the screen's state store
     * @param stateKey   key of the open flag, unique within the store
     */
    public DropdownController(UiStateStore stateStore, String stateKey) {
        this.stateStore = stateStore;
        this.stateKey = stateKey;
    }

    private UiState<Boolean> openState() {
        return stateStore.state(stateKey, false);
    }

    /**
     * Opens the list of an enum setting under a control. Choosing an option sets the value, saves it and closes the list.
     *
     * @param setting the setting whose constants are listed
     * @param anchor  the control the list opens from; its bounds are read now, while it is laid out
     * @param save    persists the owning module or registry after the value changed
     * @param <T>     the enum type of the setting
     */
    public <T extends Enum<T>> void open(EnumSetting<T> setting, ButtonNode anchor, Runnable save) {
        UiBounds bounds = anchor.bounds();
        Placement placement = new Placement(bounds.right(), bounds.positionY(), bounds.bottom());
        IntFunction<DropdownMenuNode<?>> menuFactory = visibleRows -> new DropdownMenuNode<>(setting.getConstants(), setting::formatValueForDisplay,
                setting.getValue(), visibleRows, choice -> {
            setting.setValue(choice);
            save.run();
            close();
        });
        openList = new Open(setting, placement, setting.getConstants().size(), menuFactory);
        openedScreenSize = null;
        openState().set(true);
    }

    /**
     * Closes the list without changing the setting.
     */
    public void close() {
        openState().set(false);
        openList = null;
        openedScreenSize = null;
    }

    /**
     * Whether a list is open.
     *
     * @return true while the list should be part of the composed tree
     */
    public boolean isOpen() {
        return openState().get() && openList != null;
    }

    /**
     * Whether the open list belongs to a setting.
     *
     * @param setting the setting to check
     * @return true while that setting's list is open
     */
    public boolean isOpenFor(EnumSetting<?> setting) {
        return isOpen() && openList.setting() == setting;
    }

    /**
     * Composes the open list inside a full-screen catcher that closes the list on any press or scroll outside it. The list
     * closes instead of being laid out again when the window size changed since it opened, because its position is stale.
     *
     * @param screenWidth  the width of the screen in UI pixels
     * @param screenHeight the height of the screen in UI pixels, used to decide which side the list opens to
     * @return the composed dropdown, or null when no list is open
     */
    public @Nullable UiNode popupOrNull(float screenWidth, float screenHeight) {
        if (!isOpen()) {
            return null;
        }
        ScreenSize currentScreen = new ScreenSize(screenWidth, screenHeight);
        if (openedScreenSize == null) {
            openedScreenSize = currentScreen;
        }
        else if (!openedScreenSize.equals(currentScreen)) {
            close();
            return null;
        }

        Placement placement = openList.placement();
        int belowTop = placement.bottom() + ANCHOR_GAP;
        int aboveBottom = placement.top() - ANCHOR_GAP;
        int roomBelow = (int) screenHeight - SCREEN_MARGIN - belowTop;
        int roomAbove = aboveBottom - SCREEN_MARGIN;
        int fullHeight = DropdownMenuNode.heightFor(DropdownMenuNode.visibleRowsFor(openList.optionCount(), Integer.MAX_VALUE));
        boolean opensBelow = roomBelow >= Math.min(fullHeight, roomAbove);
        int visibleRows = DropdownMenuNode.visibleRowsFor(openList.optionCount(), opensBelow ? roomBelow : roomAbove);
        int listHeight = DropdownMenuNode.heightFor(visibleRows);

        DropdownMenuNode<?> menu = openList.menuFactory().apply(visibleRows);
        menu.right(Math.round(screenWidth) - placement.right()).top(opensBelow ? belowTop : aboveBottom - listHeight);
        return new DismissOverlayNode(menu, this::close);
    }

    /**
     * Full-screen catcher around an open list. A press outside the list closes it, and so does a scroll, because the
     * settings column would otherwise move under the list. Input over the list stops here, so it never reaches the
     * settings behind, and keyboard focus stays in the list.
     */
    private static class DismissOverlayNode extends PositionedNode<DismissOverlayNode> {
        private final DropdownMenuNode<?> menu;
        private final Runnable onDismiss;

        /**
         * Creates the catcher.
         *
         * @param menu      the list, whose bounds decide what counts as inside
         * @param onDismiss closes the list
         */
        DismissOverlayNode(DropdownMenuNode<?> menu, Runnable onDismiss) {
            this.menu = menu;
            this.onDismiss = onDismiss;
            full();
            addChild(menu);
        }

        @Override
        public boolean hitTarget() {
            return true;
        }

        @Override
        public boolean trapsFocus() {
            return true;
        }

        @Override
        public boolean onPointerPress(UiEvent.PointerPress event) {
            dismissOutside(event.pointerX(), event.pointerY());
            return true;
        }

        @Override
        public boolean onPointerScroll(float pointerX, float pointerY, float delta) {
            dismissOutside(pointerX, pointerY);
            return true;
        }

        private void dismissOutside(float pointerX, float pointerY) {
            if (!menu.bounds().contains(pointerX, pointerY)) {
                onDismiss.run();
            }
        }
    }

    /**
     * An open list: whose it is, where its control is, how many options it lists, and how to build it.
     *
     * @param setting     the setting whose options are listed
     * @param placement   where the control that opened the list sits
     * @param optionCount the number of options the list shows
     * @param menuFactory builds the list node for the current value from the number of rows that fit
     */
    private record Open(EnumSetting<?> setting, Placement placement, int optionCount, IntFunction<DropdownMenuNode<?>> menuFactory) {}

    /**
     * Where a control sits on screen, in UI pixels.
     *
     * @param right  the control's right edge
     * @param top    the control's top edge
     * @param bottom the control's bottom edge
     */
    private record Placement(int right, int top, int bottom) {}

    /**
     * Size of the screen the list was placed on, so a resize closes the list.
     *
     * @param width  the screen width in UI pixels
     * @param height the screen height in UI pixels
     */
    private record ScreenSize(float width, float height) {}
}

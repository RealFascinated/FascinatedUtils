package cc.fascinated.fascinatedutils.gui.components;

import cc.fascinated.fascinatedutils.gui.layout.node.PositionedNode;
import cc.fascinated.fascinatedutils.gui.node.control.ButtonNode;
import cc.fascinated.fascinatedutils.gui.theme.UiMetrics;

/**
 * Slot for an icon button in a row, which it draws in the ghost style. The slot is only as wide as the drawn icon, so row gaps and edges line up with
 * what the player sees. The button's larger hover and click area extends past the slot on both sides.
 */
public class IconSlot extends PositionedNode<IconSlot> {

    /**
     * Row gap at which two neighbouring slots have touching, non-overlapping buttons. Use it for rows that hold slots.
     */
    public static final int ROW_GAP = 16;

    /**
     * Width of a slot: what the icons actually cover, as their images have transparent padding around this.
     */
    public static final int WIDTH = 10;

    private static final int ICON_SIZE = 16;
    private static final int OVERHANG = (UiMetrics.COMPACT_CONTROL_HEIGHT - WIDTH) / 2;

    /**
     * Creates the slot and sizes the button to match every other slot.
     *
     * @param button the icon button to host
     */
    public IconSlot(ButtonNode button) {
        size(WIDTH, UiMetrics.COMPACT_CONTROL_HEIGHT).alignY(0.5f);
        addChild(button.setVariant(ButtonNode.ButtonVariant.GHOST)
                .setIconSize(ICON_SIZE)
                .size(UiMetrics.COMPACT_CONTROL_HEIGHT, UiMetrics.COMPACT_CONTROL_HEIGHT)
                .left(-OVERHANG));
    }
}

package cc.fascinated.fascinatedutils.gui.node.display.media;

import cc.fascinated.fascinatedutils.gui.layout.node.PositionedNode;
import cc.fascinated.fascinatedutils.gui.render.AlumiteGuiRenderer;
import cc.fascinated.fascinatedutils.platform.gui.item.ItemIcon;

/**
 * A GUI item icon sized to fit the icon and its count overlay.
 */
public class ItemStackNode extends PositionedNode<ItemStackNode> {
    /**
     * Edge length of an item icon in pixels.
     */
    public static final int ICON_SIZE = 16;

    private final ItemIcon icon;

    /**
     * Creates an icon node.
     *
     * @param icon the handle to draw; an empty icon keeps its size
     */
    public ItemStackNode(ItemIcon icon) {
        this.icon = icon;
    }

    @Override
    protected int intrinsicWidth(AlumiteGuiRenderer renderFrame, int parentWidth) {
        return renderFrame.itemWidth(icon, ICON_SIZE);
    }

    @Override
    protected int intrinsicHeight(AlumiteGuiRenderer renderFrame, int parentHeight, int resolvedWidth) {
        return ICON_SIZE;
    }

    @Override
    protected void renderSelf(AlumiteGuiRenderer renderFrame, float deltaSeconds) {
        renderFrame.drawGuiItem(icon, bounds().positionX(), bounds().positionY());
    }
}

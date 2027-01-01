package cc.fascinated.fascinatedutils.platform.gui.item;

/**
 * An inventory item that the platform can draw directly.
 */
public interface ItemIcon {
    /**
     * Checks whether the icon has an item to draw.
     *
     * @return whether the icon is empty
     */
    boolean isEmptyIcon();
}

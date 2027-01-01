package cc.fascinated.fascinatedutils.platform.hud.status;

import cc.fascinated.fascinatedutils.platform.gui.item.ItemIcon;

import cc.fascinated.fascinatedutils.platform.hud.HudInputSignature;
import java.util.List;

/**
 * Reads the local player's worn armor, held items and their durability without exposing the game's item types.
 * Rows are always listed in the same order: the four armor slots from head to feet, then the off hand, then the main
 * hand.
 */
public interface EquipmentView {
    /**
     * Mixes everything {@link #read()} depends on into the panel's fingerprint: each row's item and its components,
     * stack count and inventory total.
     *
     * @param signature the fingerprint being built for this frame
     */
    void hashInto(HudInputSignature signature);

    /**
     * Reads the current equipment. Called only when {@link #hashInto} changes.
     *
     * @return one row per slot in the order above; empty rows when there is no local player or the slot is empty
     */
    List<Row> read();

    /**
     * Reads the sample equipment shown in the HUD editor when nothing is worn.
     *
     * @return one row per slot in the order above
     */
    List<Row> readPreview();

    /**
     * One equipment slot at the moment it was read.
     *
     * @param empty          whether the slot holds no item
     * @param icon           the item's icon; {@code null} when empty
     * @param totalIcon      the icon showing the player's total of this item across the inventory when that applies,
     *                       otherwise the same as {@code icon}; {@code null} when empty
     * @param inventoryTotal the total of this item across the inventory, or 0 when the item is damageable or does not
     *                       stack
     * @param durability     the remaining durability
     * @param maxDurability  the durability of a new item, or 0 when the item has no durability
     * @param unbreakable    whether the item is flagged unbreakable
     */
    record Row(boolean empty, ItemIcon icon, ItemIcon totalIcon, int inventoryTotal, int durability, int maxDurability, boolean unbreakable) {
    }
}

package cc.fascinated.fascinatedutils.systems.modules.impl.inventorytweaks.click;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;

/**
 * The inventory clicks and screen state that inventory tweaks use, behind one seam. The shared tweak logic is written
 * once against this interface; each game version implements it with its own click type and screen classes.
 * Screen-bound methods act on the container screen that is open, and {@link #swapWithHotbar} works with no screen open.
 */
public interface InventoryActions {

    /**
     * Returns the slot under the mouse on the last frame of the open container screen.
     *
     * @return the hovered slot, or null when no container screen is open or the mouse is over no slot
     */
    Slot hoveredSlot();

    /**
     * Returns the menu whose slots the open container screen displays.
     *
     * @return the open menu, or null when no container screen is open
     */
    AbstractContainerMenu menu();

    /**
     * Clicks a slot through the open container screen, so the screen's own slot handling runs.
     *
     * @param slot        the slot to click
     * @param slotId      the index of the slot in the menu
     * @param mouseButton the mouse button to click with (0 = left, 1 = right)
     */
    void pickup(Slot slot, int slotId, int mouseButton);

    /**
     * Shift-clicks a slot through the open container screen, moving its stack to the other inventory.
     *
     * @param slot   the slot to shift-click
     * @param slotId the index of the slot in the menu
     */
    void quickMove(Slot slot, int slotId);

    /**
     * Swaps a container slot with a hotbar slot through the game mode, so it works with no screen open.
     *
     * @param player     the local player whose inventory menu holds the slot
     * @param slotId     the index of the container slot to swap
     * @param hotbarSlot the hotbar index (0-8) to swap with
     */
    void swapWithHotbar(LocalPlayer player, int slotId, int hotbarSlot);
}

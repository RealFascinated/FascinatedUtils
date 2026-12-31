package cc.fascinated.fascinatedutils.systems.modules.impl.inventorytweaks.move;

import cc.fascinated.fascinatedutils.mixininterface.gui.AbstractContainerScreenAccess;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;

/**
 * Sends the inventory clicks the inventory tweaks make. Lives per version because the game's click
 * type enum was renamed; the shared inventory tweak logic only passes these calls through.
 */
public class SlotClicker {

    /**
     * Left or right clicks a slot through the open screen, so the screen's own slot handling runs.
     *
     * @param screen      the open container screen
     * @param slot        the slot to click
     * @param slotId      index of the slot in the container menu
     * @param mouseButton the mouse button to click with (0 = left, 1 = right)
     */
    public static void pickup(AbstractContainerScreenAccess screen, Slot slot, int slotId, int mouseButton) {
        screen.alumite$clickSlot(slot, slotId, mouseButton, ContainerInput.PICKUP);
    }

    /**
     * Shift-clicks a slot through the open screen, moving its stack to the other inventory.
     *
     * @param screen the open container screen
     * @param slot   the slot to shift-click
     * @param slotId index of the slot in the container menu
     */
    public static void quickMove(AbstractContainerScreenAccess screen, Slot slot, int slotId) {
        screen.alumite$clickSlot(slot, slotId, 0, ContainerInput.QUICK_MOVE);
    }

    /**
     * Swaps a container slot with a hotbar slot. Used when no screen is open, so the click goes
     * straight to the game mode.
     *
     * @param gameMode    the game mode that sends the click to the server
     * @param player      the local player whose inventory menu holds the slot
     * @param slotId      index of the container slot to swap
     * @param hotbarSlot  hotbar index (0-8) to swap with
     */
    public static void swap(MultiPlayerGameMode gameMode, LocalPlayer player, int slotId, int hotbarSlot) {
        gameMode.handleContainerInput(player.inventoryMenu.containerId, slotId, hotbarSlot, ContainerInput.SWAP, player);
    }
}

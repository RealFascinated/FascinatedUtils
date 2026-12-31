package cc.fascinated.fascinatedutils.mixininterface.gui;

import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;

/**
 * Exposes the container screen state that inventory mouse gestures read, since their Fabric listeners live outside the screen mixin.
 */
public interface AbstractContainerScreenAccess {

    /**
     * @return the slot under the mouse on the last frame, or null when the mouse is over no slot
     */
    Slot alumite$getHoveredSlot();

    /**
     * @return the menu whose slots the screen displays
     */
    AbstractContainerMenu alumite$getMenu();

    /**
     * Clicks a slot exactly as the screen does for a mouse click, so quick move goes through vanilla's logic.
     *
     * @param slot the slot to click
     * @param slotId the index of the slot in the menu
     * @param buttonNum the mouse button number
     * @param containerInput the kind of click
     */
    void alumite$clickSlot(Slot slot, int slotId, int buttonNum, ContainerInput containerInput);
}

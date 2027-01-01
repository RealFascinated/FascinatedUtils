package cc.fascinated.fascinatedutils.mixininterface.gui;

import java.util.List;
import net.minecraft.client.gui.components.inventory.SlotGroup;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import org.jspecify.annotations.Nullable;

/**
 * Exposes the container screen state that inventory actions read. In 26.4.1 clicks go through the slot widget that
 * displays a slot, so the screen also exposes its slot groups and the widget click.
 */
public interface AbstractContainerScreenAccess {

    /**
     * @return the slot under the mouse on the last frame, or null when the mouse is over no slot
     */
    @Nullable Slot alumite$getHoveredSlot();

    /**
     * @return the menu whose slots the screen displays
     */
    AbstractContainerMenu alumite$getMenu();

    /**
     * @return the slot groups that hold the slot widgets the screen displays
     */
    List<SlotGroup> alumite$getSlotGroups();

    /**
     * Clicks a slot widget exactly as the screen does for a mouse click, so the click runs through the screen's own path.
     *
     * @param slotWidget the widget that displays the slot, or null when no slot group shows it
     * @param slotId the index of the slot in the menu
     * @param buttonNum the mouse button number
     * @param containerInput the kind of click
     */
    void alumite$clickSlotWidget(@Nullable SlotWidget slotWidget, int slotId, int buttonNum, ContainerInput containerInput);
}

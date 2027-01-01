package cc.fascinated.fascinatedutils.systems.modules.impl.inventorytweaks.click;

import cc.fascinated.fascinatedutils.mixininterface.gui.AbstractContainerScreenAccess;
import cc.fascinated.fascinatedutils.platform.gui.screen.GuiScreens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.inventory.SlotGroup;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import org.jspecify.annotations.Nullable;

/**
 * Inventory actions for the 26.4.1 game version. Clicks go through the slot widget that displays the slot, the same path a
 * mouse click takes. Screen-bound actions read the open container screen on each call, because the gestures only run while
 * their container screen is the open one.
 */
public class VanillaInventoryActions implements InventoryActions {

    /**
     * Returns the open container screen as its access interface.
     *
     * @return the open container screen, or null when the open screen is not a container screen
     */
    private AbstractContainerScreenAccess openContainerScreen() {
        return GuiScreens.currentScreen() instanceof AbstractContainerScreenAccess access ? access : null;
    }

    /**
     * Finds the slot widget that displays the given slot.
     *
     * @param containerScreen the open container screen whose slot groups are searched
     * @param slot            the slot to look up
     * @return the widget that displays the slot, or null when no slot group shows it
     */
    private @Nullable SlotWidget findSlotWidget(AbstractContainerScreenAccess containerScreen, Slot slot) {
        for (SlotGroup slotGroup : containerScreen.alumite$getSlotGroups()) {
            for (SlotWidget slotWidget : slotGroup.children()) {
                if (slotWidget.slot() == slot) {
                    return slotWidget;
                }
            }
        }
        return null;
    }

    @Override
    public Slot hoveredSlot() {
        AbstractContainerScreenAccess containerScreen = openContainerScreen();
        return containerScreen == null ? null : containerScreen.alumite$getHoveredSlot();
    }

    @Override
    public AbstractContainerMenu menu() {
        AbstractContainerScreenAccess containerScreen = openContainerScreen();
        return containerScreen == null ? null : containerScreen.alumite$getMenu();
    }

    @Override
    public void pickup(Slot slot, int slotId, int mouseButton) {
        AbstractContainerScreenAccess containerScreen = openContainerScreen();
        if (containerScreen != null) {
            containerScreen.alumite$clickSlotWidget(findSlotWidget(containerScreen, slot), slotId, mouseButton, ContainerInput.PICKUP);
        }
    }

    @Override
    public void quickMove(Slot slot, int slotId) {
        AbstractContainerScreenAccess containerScreen = openContainerScreen();
        if (containerScreen != null) {
            containerScreen.alumite$clickSlotWidget(findSlotWidget(containerScreen, slot), slotId, 0, ContainerInput.QUICK_MOVE);
        }
    }

    @Override
    public void swapWithHotbar(LocalPlayer player, int slotId, int hotbarSlot) {
        MultiPlayerGameMode gameMode = Minecraft.getInstance().gameMode;
        gameMode.handleContainerInput(player.inventoryMenu.containerId, slotId, hotbarSlot, ContainerInput.SWAP, player);
    }
}

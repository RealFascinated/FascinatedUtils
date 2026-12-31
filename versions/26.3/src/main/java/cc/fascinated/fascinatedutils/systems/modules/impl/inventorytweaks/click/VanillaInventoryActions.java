package cc.fascinated.fascinatedutils.systems.modules.impl.inventorytweaks.click;

import cc.fascinated.fascinatedutils.mixininterface.gui.AbstractContainerScreenAccess;
import cc.fascinated.fascinatedutils.platform.gui.screen.GuiScreens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;

/**
 * Inventory actions for the 26.x game versions, which send clicks as {@link ContainerInput}. Screen-bound actions read the
 * open container screen on each call, because the gestures only run while their container screen is the open one.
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
            containerScreen.alumite$clickSlot(slot, slotId, mouseButton, ContainerInput.PICKUP);
        }
    }

    @Override
    public void quickMove(Slot slot, int slotId) {
        AbstractContainerScreenAccess containerScreen = openContainerScreen();
        if (containerScreen != null) {
            containerScreen.alumite$clickSlot(slot, slotId, 0, ContainerInput.QUICK_MOVE);
        }
    }

    @Override
    public void swapWithHotbar(LocalPlayer player, int slotId, int hotbarSlot) {
        MultiPlayerGameMode gameMode = Minecraft.getInstance().gameMode;
        gameMode.handleContainerInput(player.inventoryMenu.containerId, slotId, hotbarSlot, ContainerInput.SWAP, player);
    }
}

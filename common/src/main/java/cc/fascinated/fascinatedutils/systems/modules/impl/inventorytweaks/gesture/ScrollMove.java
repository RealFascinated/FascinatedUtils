package cc.fascinated.fascinatedutils.systems.modules.impl.inventorytweaks.gesture;

import cc.fascinated.fascinatedutils.systems.modules.impl.inventorytweaks.click.InventoryActions;
import cc.fascinated.fascinatedutils.systems.modules.impl.inventorytweaks.InventoryTweaksModule;
import cc.fascinated.fascinatedutils.systems.modules.metadata.Feature;
import net.minecraft.client.Minecraft;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class ScrollMove extends Feature<InventoryTweaksModule> {

    public ScrollMove(InventoryTweaksModule module) {
        super(module);
    }

    public boolean isEnabled() {
        return getModule().isEnabled() && getModule().getScrollMove().isEnabled();
    }

    /**
     * Moves items for {@code ticks} scroll steps. Negative ticks push the hovered item to the
     * other inventory; positive ticks pull a matching item from the other inventory.
     *
     * @param ticks       accumulated scroll ticks (negative = push, positive = pull)
     * @param hoveredSlot the slot currently under the cursor
     * @param menu        the active container menu
     * @param actions   the inventory actions that send the clicks to the open container screen
     */
    public void scroll(int ticks, Slot hoveredSlot, AbstractContainerMenu menu, InventoryActions actions) {
        boolean push = ticks < 0;
        int count = Math.abs(ticks);
        for (int i = 0; i < count; i++) {
            if (!hoveredSlot.hasItem()) {
                break;
            }
            if (push) {
                moveOne(hoveredSlot, true, menu, actions);
            }
            else {
                boolean hoveredInPlayerInv = hoveredSlot.container == Minecraft.getInstance().player.getInventory();
                Slot source = findMatchingSource(!hoveredInPlayerInv, hoveredSlot.getItem(), menu);
                if (source == null) {
                    break;
                }
                moveOne(source, true, menu, actions);
            }
        }
    }

    private void moveOne(Slot source, boolean toOtherSide, AbstractContainerMenu menu, InventoryActions actions) {
        ItemStack sourceStack = source.getItem();
        if (sourceStack.isEmpty()) {
            return;
        }

        boolean sourceInPlayerInv = source.container == Minecraft.getInstance().player.getInventory();
        boolean targetInPlayerInv = toOtherSide != sourceInPlayerInv;

        Slot target = findTarget(targetInPlayerInv, sourceStack, menu);
        if (target == null) {
            return;
        }

        int sourceId = menu.slots.indexOf(source);
        int targetId = menu.slots.indexOf(target);

        actions.pickup(source, sourceId, 0);
        actions.pickup(target, targetId, 1);
        if (!Minecraft.getInstance().player.containerMenu.getCarried().isEmpty()) {
            actions.pickup(source, sourceId, 0);
        }
    }

    private Slot findTarget(boolean inPlayerInv, ItemStack item, AbstractContainerMenu menu) {
        Slot emptyFallback = null;
        for (Slot slot : menu.slots) {
            if (isInPlayerInventory(slot) != inPlayerInv) {
                continue;
            }
            if (slot.hasItem()) {
                ItemStack existing = slot.getItem();
                if (ItemStack.isSameItemSameComponents(existing, item) && existing.getCount() < slot.getMaxStackSize(existing)) {
                    return slot;
                }
            }
            else if (emptyFallback == null && slot.mayPlace(item)) {
                emptyFallback = slot;
            }
        }
        return emptyFallback;
    }

    private Slot findMatchingSource(boolean inPlayerInv, ItemStack filter, AbstractContainerMenu menu) {
        for (Slot slot : menu.slots) {
            if (isInPlayerInventory(slot) != inPlayerInv) {
                continue;
            }
            if (slot.hasItem() && ItemStack.isSameItemSameComponents(slot.getItem(), filter)) {
                return slot;
            }
        }
        return null;
    }

    /**
     * Tells whether a slot belongs to the player's own inventory rather than the open container.
     *
     * @param slot the slot to test
     * @return true when the slot is in the player's inventory
     */
    private static boolean isInPlayerInventory(Slot slot) {
        return slot.container == Minecraft.getInstance().player.getInventory();
    }
}

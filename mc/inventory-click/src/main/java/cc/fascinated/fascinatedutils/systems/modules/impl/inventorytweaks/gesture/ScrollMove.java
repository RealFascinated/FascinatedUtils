package cc.fascinated.fascinatedutils.systems.modules.impl.inventorytweaks.gesture;

import cc.fascinated.fascinatedutils.mixininterface.gui.AbstractContainerScreenAccess;
import cc.fascinated.fascinatedutils.systems.modules.impl.inventorytweaks.InventoryTweaksModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.inventorytweaks.move.SlotClicker;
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
     * @param screen      the open container screen the clicks are sent through
     */
    public void scroll(int ticks, Slot hoveredSlot, AbstractContainerMenu menu, AbstractContainerScreenAccess screen) {
        boolean push = ticks < 0;
        int count = Math.abs(ticks);
        for (int i = 0; i < count; i++) {
            if (push) {
                if (!hoveredSlot.hasItem()) {
                    break;
                }
                moveOne(hoveredSlot, true, menu, screen);
            }
            else {
                if (!hoveredSlot.hasItem()) {
                    break;
                }
                boolean hoveredInPlayerInv = hoveredSlot.container == Minecraft.getInstance().player.getInventory();
                Slot source = findMatchingSource(!hoveredInPlayerInv, hoveredSlot.getItem(), menu);
                if (source == null) {
                    break;
                }
                moveOne(source, true, menu, screen);
            }
        }
    }

    private void moveOne(Slot source, boolean toOtherSide, AbstractContainerMenu menu, AbstractContainerScreenAccess screen) {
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

        SlotClicker.pickup(screen, source, sourceId, 0);
        SlotClicker.pickup(screen, target, targetId, 1);
        if (!Minecraft.getInstance().player.containerMenu.getCarried().isEmpty()) {
            SlotClicker.pickup(screen, source, sourceId, 0);
        }
    }

    private Slot findTarget(boolean inPlayerInv, ItemStack item, AbstractContainerMenu menu) {
        Slot emptyFallback = null;
        for (Slot slot : menu.slots) {
            boolean slotInPlayerInv = slot.container == Minecraft.getInstance().player.getInventory();
            if (slotInPlayerInv != inPlayerInv) {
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
            boolean slotInPlayerInv = slot.container == Minecraft.getInstance().player.getInventory();
            if (slotInPlayerInv != inPlayerInv) {
                continue;
            }
            if (slot.hasItem() && ItemStack.isSameItemSameComponents(slot.getItem(), filter)) {
                return slot;
            }
        }
        return null;
    }
}

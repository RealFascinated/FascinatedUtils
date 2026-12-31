package cc.fascinated.fascinatedutils.systems.modules.impl.inventorytweaks.move;

import cc.fascinated.fascinatedutils.mixininterface.gui.AbstractContainerScreenAccess;
import cc.fascinated.fascinatedutils.systems.modules.impl.inventorytweaks.InventoryTweaksModule;
import cc.fascinated.fascinatedutils.systems.modules.metadata.Feature;
import net.minecraft.world.inventory.Slot;

import java.util.Set;

public class QuickMove extends Feature<InventoryTweaksModule> {

    public QuickMove(InventoryTweaksModule module) {
        super(module);
    }

    public boolean isEnabled() {
        return getModule().isEnabled() && getModule().getQuickMove().isEnabled();
    }

    /**
     * Records a slot as visited during a shift-drag and fires a {@code QUICK_MOVE} click if
     * the slot has not been visited yet in this drag session.
     *
     * @param slot         the slot the drag cursor entered
     * @param slotId       index of the slot in the container menu
     * @param visitedSlots set of already-visited slot indices for this drag
     * @param screen       the open container screen the click is sent through
     * @return {@code true} if the slot was newly visited and a click was sent
     */
    public boolean tryVisitSlot(Slot slot, int slotId, Set<Integer> visitedSlots, AbstractContainerScreenAccess screen) {
        if (!visitedSlots.add(slotId)) {
            return false;
        }
        SlotClicker.quickMove(screen, slot, slotId);
        return true;
    }
}

package cc.fascinated.fascinatedutils.mixin.screenextract.inventorytweaks;

import cc.fascinated.fascinatedutils.mixininterface.gui.AbstractContainerScreenAccess;
import java.util.List;
import net.minecraft.client.gui.components.inventory.SlotGroup;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/**
 * Exposes the container screen state that inventory mouse gestures use. The preview tooltip hook lives on
 * {@link SlotWidgetMixin} because 26.4.1 draws slot tooltips from the slot widget. Mouse handling is wired through
 * Fabric screen events in {@code ScreenEventRegistrar}.
 */
@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin implements AbstractContainerScreenAccess {

    @Final
    @Shadow
    protected AbstractContainerMenu menu;
    @Final
    @Shadow
    private List<SlotGroup> slotGroups;

    @Shadow
    protected abstract @Nullable SlotWidget getHoveredSlot();

    @Shadow
    protected abstract void slotClicked(@Nullable SlotWidget slotWidget, int slotId, int buttonNum, ContainerInput containerInput);

    @Override
    public @Nullable Slot alumite$getHoveredSlot() {
        SlotWidget hoveredSlotWidget = getHoveredSlot();
        return hoveredSlotWidget == null ? null : hoveredSlotWidget.slot();
    }

    @Override
    public AbstractContainerMenu alumite$getMenu() {
        return menu;
    }

    /**
     * Clicks the slot widget that wraps the given slot, so the click runs through the same path as a mouse click.
     * The slot is not in a widget when it belongs to no slot group, in which case the screen still sends the click to the server.
     *
     * @param slot the slot to click
     * @param slotId the index of the slot in the menu
     * @param buttonNum the mouse button number
     * @param containerInput the kind of click
     */
    @Override
    public void alumite$clickSlot(Slot slot, int slotId, int buttonNum, ContainerInput containerInput) {
        slotClicked(alumite$findSlotWidget(slot), slotId, buttonNum, containerInput);
    }

    /**
     * Finds the slot widget that displays the given slot.
     *
     * @param slot the slot to look up
     * @return the widget that displays the slot, or null when no slot group shows it
     */
    private @Nullable SlotWidget alumite$findSlotWidget(Slot slot) {
        for (SlotGroup slotGroup : slotGroups) {
            for (SlotWidget slotWidget : slotGroup.children()) {
                if (slotWidget.slot() == slot) {
                    return slotWidget;
                }
            }
        }
        return null;
    }
}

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
 * Exposes the container screen state that inventory actions use. The preview tooltip hook lives on another mixin, and
 * mouse handling is wired through Fabric screen events in {@code ScreenEventRegistrar}.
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

    @Override
    public List<SlotGroup> alumite$getSlotGroups() {
        return slotGroups;
    }

    @Override
    public void alumite$clickSlotWidget(@Nullable SlotWidget slotWidget, int slotId, int buttonNum, ContainerInput containerInput) {
        slotClicked(slotWidget, slotId, buttonNum, containerInput);
    }
}

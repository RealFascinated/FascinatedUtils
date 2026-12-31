package cc.fascinated.fascinatedutils.mixin.screenextract.inventorytweaks;

import cc.fascinated.fascinatedutils.mixininterface.gui.AbstractContainerScreenAccess;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/**
 * Exposes the container screen state that inventory actions use. The preview tooltip hook lives on another mixin, and
 * mouse handling is wired through Fabric screen events in {@code ScreenEventRegistrar}.
 */
@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin implements AbstractContainerScreenAccess {

    @Shadow
    protected Slot hoveredSlot;
    @Final
    @Shadow
    protected AbstractContainerMenu menu;

    @Shadow
    protected abstract void slotClicked(Slot slot, int slotId, int buttonNum, ContainerInput containerInput);

    @Override
    public Slot alumite$getHoveredSlot() {
        return hoveredSlot;
    }

    @Override
    public AbstractContainerMenu alumite$getMenu() {
        return menu;
    }

    @Override
    public void alumite$clickSlot(Slot slot, int slotId, int buttonNum, ContainerInput containerInput) {
        slotClicked(slot, slotId, buttonNum, containerInput);
    }
}

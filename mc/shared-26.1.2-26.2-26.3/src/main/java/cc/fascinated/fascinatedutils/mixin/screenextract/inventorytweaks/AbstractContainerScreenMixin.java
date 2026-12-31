package cc.fascinated.fascinatedutils.mixin.screenextract.inventorytweaks;

import cc.fascinated.fascinatedutils.mixininterface.gui.AbstractContainerScreenAccess;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.containerpreview.ContainerPreviewModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.containerpreview.render.ContainerPreviewRenderer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Replaces the container tooltip with the container preview, and exposes the screen state that inventory mouse gestures use.
 * Mouse handling is wired through Fabric screen events in {@code ScreenEventRegistrar}.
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

    @Inject(method = "extractTooltip", at = @At("HEAD"), cancellable = true)
    private void alumite$replaceTooltipWithPreview(GuiGraphicsExtractor graphics, int mouseX, int mouseY, CallbackInfo ci) {
        if (!menu.getCarried().isEmpty()) {
            return;
        }
        ModuleRegistry.INSTANCE.getModule(ContainerPreviewModule.class).ifPresent(module -> {
            if (ContainerPreviewRenderer.renderPreview(module, graphics, hoveredSlot, mouseX, mouseY)) {
                ci.cancel();
            }
        });
    }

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

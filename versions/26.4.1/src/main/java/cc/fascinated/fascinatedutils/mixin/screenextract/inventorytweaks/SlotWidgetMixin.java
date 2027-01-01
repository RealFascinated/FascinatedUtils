package cc.fascinated.fascinatedutils.mixin.screenextract.inventorytweaks;

import cc.fascinated.fascinatedutils.mixininterface.gui.AbstractContainerScreenAccess;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.containerpreview.ContainerPreviewModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.containerpreview.render.ContainerPreviewRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Replaces the hovered slot's item tooltip with the container preview. In 26.4.1 the slot widget draws its own tooltip,
 * so the hook sits on that tooltip pass and cancels it only when the preview draws.
 */
@Mixin(SlotWidget.class)
public abstract class SlotWidgetMixin {

    @Final
    @Shadow
    protected Minecraft minecraft;

    @Shadow
    public abstract Slot slot();

    @Inject(method = "extractTooltipForNextRenderPass", at = @At("HEAD"), cancellable = true)
    private void alumite$replaceTooltipWithPreview(GuiGraphicsExtractor graphics, CallbackInfo callbackInfo) {
        if (!(minecraft.gui.screen() instanceof AbstractContainerScreenAccess containerScreen)) {
            return;
        }
        if (!containerScreen.alumite$getMenu().getCarried().isEmpty() || containerScreen.alumite$getHoveredSlot() != slot()) {
            return;
        }
        int mouseX = (int) minecraft.mouseHandler.getScaledXPos(minecraft.getWindow());
        int mouseY = (int) minecraft.mouseHandler.getScaledYPos(minecraft.getWindow());
        ModuleRegistry.INSTANCE.getModule(ContainerPreviewModule.class).ifPresent(module -> {
            if (ContainerPreviewRenderer.renderPreview(module, graphics, slot(), mouseX, mouseY)) {
                callbackInfo.cancel();
            }
        });
    }
}

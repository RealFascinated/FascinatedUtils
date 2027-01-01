package cc.fascinated.fascinatedutils.mixin.screenextract.containerpreview;

import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.containerpreview.ContainerPreviewModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.containerpreview.render.ContainerPreviewRenderer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Replaces the container tooltip with the container preview.
 */
@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenTooltipMixin {

    @Shadow
    protected Slot hoveredSlot;
    @Final
    @Shadow
    protected AbstractContainerMenu menu;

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
}

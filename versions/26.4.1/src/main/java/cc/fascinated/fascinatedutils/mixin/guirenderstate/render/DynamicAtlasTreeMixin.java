package cc.fascinated.fascinatedutils.mixin.guirenderstate.render;

import cc.fascinated.fascinatedutils.renderer.text.atlas.FailedSlotSizes;
import net.minecraft.client.renderer.texture.DynamicAtlasTree;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Skips the parts of a texture atlas that are known to be too full for a slot.
 */
@Mixin(DynamicAtlasTree.class)
public class DynamicAtlasTreeMixin {
    @Unique
    @Nullable
    private FailedSlotSizes alumite$failedSizes;

    @Inject(method = "insertInner", at = @At("HEAD"), cancellable = true)
    private void alumite$skipFullNode(int slotWidth, int slotHeight, int spacing, CallbackInfoReturnable<Object> info) {
        if (this.alumite$failedSizes != null && this.alumite$failedSizes.rulesOut(slotWidth, slotHeight)) {
            info.setReturnValue(null);
        }
    }

    @Inject(method = "insertInner", at = @At("RETURN"))
    private void alumite$rememberFailedSize(int slotWidth, int slotHeight, int spacing, CallbackInfoReturnable<Object> info) {
        if (info.getReturnValue() != null) {
            return;
        }
        if (this.alumite$failedSizes == null) {
            this.alumite$failedSizes = new FailedSlotSizes();
        }
        this.alumite$failedSizes.remember(slotWidth, slotHeight);
    }
}

package cc.fascinated.fascinatedutils.mixin.guirenderstate.render;

import cc.fascinated.fascinatedutils.renderer.text.atlas.FailedSlotSizes;
import com.mojang.blaze3d.font.GlyphBitmap;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Skips the parts of a font sheet that are known to be too full for a glyph.
 */
@Mixin(targets = "net.minecraft.client.gui.font.FontTexture$Node")
public class FontTextureNodeMixin {
    @Unique
    @Nullable
    private FailedSlotSizes alumite$failedSizes;

    @Inject(method = "insert", at = @At("HEAD"), cancellable = true)
    private void alumite$skipFullNode(GlyphBitmap glyph, CallbackInfoReturnable<Object> info) {
        if (this.alumite$failedSizes != null && this.alumite$failedSizes.rulesOut(glyph.getPixelWidth(), glyph.getPixelHeight())) {
            info.setReturnValue(null);
        }
    }

    @Inject(method = "insert", at = @At("RETURN"))
    private void alumite$rememberFailedSize(GlyphBitmap glyph, CallbackInfoReturnable<Object> info) {
        if (info.getReturnValue() != null) {
            return;
        }
        if (this.alumite$failedSizes == null) {
            this.alumite$failedSizes = new FailedSlotSizes();
        }
        this.alumite$failedSizes.remember(glyph.getPixelWidth(), glyph.getPixelHeight());
    }
}

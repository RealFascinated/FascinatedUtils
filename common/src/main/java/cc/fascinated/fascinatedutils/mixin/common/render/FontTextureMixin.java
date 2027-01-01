package cc.fascinated.fascinatedutils.mixin.common.render;

import cc.fascinated.fascinatedutils.renderer.text.atlas.GlyphSheetSizing;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.gui.font.FontTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Creates a font's overflow sheets larger than vanilla's 256px, see {@link GlyphSheetSizing}.
 */
@Mixin(FontTexture.class)
public class FontTextureMixin {
    @Unique
    private int alumite$sheetSize;

    @ModifyExpressionValue(method = "<init>", at = @At(value = "CONSTANT", args = "intValue=256"))
    private int alumite$resizeSheet(int vanillaSize) {
        this.alumite$sheetSize = GlyphSheetSizing.INSTANCE.sheetSize(vanillaSize);
        return this.alumite$sheetSize;
    }

    @ModifyExpressionValue(method = "add", at = @At(value = "CONSTANT", args = "floatValue=256.0"))
    private float alumite$scaleTextureCoordinates(float vanillaSize) {
        return Math.max(vanillaSize, this.alumite$sheetSize);
    }
}

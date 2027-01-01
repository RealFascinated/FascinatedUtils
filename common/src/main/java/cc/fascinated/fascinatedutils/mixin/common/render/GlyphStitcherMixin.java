package cc.fascinated.fascinatedutils.mixin.common.render;

import cc.fascinated.fascinatedutils.renderer.text.atlas.GlyphSheetSizing;
import com.mojang.blaze3d.font.GlyphBitmap;
import com.mojang.blaze3d.font.GlyphInfo;
import net.minecraft.client.gui.font.FontTexture;
import net.minecraft.client.gui.font.GlyphStitcher;
import net.minecraft.client.gui.font.glyphs.BakedSheetGlyph;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * Tells the sheet sizing whether a font's next sheet would be an overflow sheet.
 */
@Mixin(GlyphStitcher.class)
public class GlyphStitcherMixin {
    @Shadow
    @Final
    private List<FontTexture> textures;

    @Inject(method = "stitch", at = @At("HEAD"))
    private void alumite$beginStitch(GlyphInfo glyphInfo, GlyphBitmap glyphBitmap, CallbackInfoReturnable<BakedSheetGlyph> info) {
        GlyphSheetSizing.INSTANCE.beginStitch(!this.textures.isEmpty(), glyphBitmap.isColored());
    }
}

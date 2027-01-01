package cc.fascinated.fascinatedutils.mixin.guirenderstate.gui.renderer;

import cc.fascinated.fascinatedutils.mixininterface.render.GuiItemRenderStateAlpha;
import cc.fascinated.fascinatedutils.systems.itemicon.ItemIconFadeHooks;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.gui.render.state.GuiItemRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Fades item icons with the alpha captured when their render state was submitted.
 *
 * <p>The HUD profiler hooks of the 26.x variant are not ported: they need the devtools harness, which 1.21.11 does not
 * compile yet.
 */
@Mixin(GuiRenderer.class)
public abstract class GuiRendererMixin {
    @Unique
    private static final ItemIconFadeHooks ALUMITE$ITEM_ICON_FADE = new ItemIconFadeHooks();

    /**
     * Replaces the hardcoded white tint on item atlas blits with the alpha captured at submit time, so item icons fade
     * with the rest of the GUI.
     *
     * @param color     the vanilla tint (always opaque white)
     * @param itemState the item being blitted
     * @return the premultiplied tint for the item's alpha
     */
    @ModifyArg(method = "submitBlitFromItemAtlas", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/render/state/BlitRenderState;<init>(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/client/gui/render/TextureSetup;Lorg/joml/Matrix3x2f;IIIIFFFFILnet/minecraft/client/gui/navigation/ScreenRectangle;Lnet/minecraft/client/gui/navigation/ScreenRectangle;)V"), index = 11)
    private int alumite$fadeItemAtlasBlit(int color, @Local(argsOnly = true) GuiItemRenderState itemState) {
        return ALUMITE$ITEM_ICON_FADE.premultipliedTint(color, ((GuiItemRenderStateAlpha) (Object) itemState).alumite$getAlpha());
    }
}

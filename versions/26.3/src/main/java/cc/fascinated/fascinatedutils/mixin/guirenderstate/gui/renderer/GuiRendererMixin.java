package cc.fascinated.fascinatedutils.mixin.guirenderstate.gui.renderer;

import cc.fascinated.fascinatedutils.debug.perf.core.PerfProbe;
import cc.fascinated.fascinatedutils.mixininterface.render.GuiItemRenderStateAlpha;
import cc.fascinated.fascinatedutils.systems.itemicon.ItemIconFadeHooks;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.state.gui.GuiItemRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiRenderer.class)
public abstract class GuiRendererMixin {
    @Unique
    private static final PerfProbe.Section ALUMITE$PREPARE_SECTION = PerfProbe.INSTANCE.section("gui.prepare");
    @Unique
    private static final ItemIconFadeHooks ALUMITE$ITEM_ICON_FADE = new ItemIconFadeHooks();
    @Unique
    private long alumite$prepareToken;

    /**
     * Replaces the hardcoded white tint on item atlas blits with the alpha captured at submit time, so item icons fade
     * with the rest of the GUI.
     *
     * @param color     the vanilla tint (always opaque white)
     * @param itemState the item being blitted
     * @return the premultiplied tint for the item's alpha
     */
    @ModifyArg(method = "submitBlitFromItemAtlas", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/state/gui/BlitRenderState;<init>"), index = 11)
    private int alumite$fadeItemAtlasBlit(int color, @Local(argsOnly = true) GuiItemRenderState itemState) {
        return ALUMITE$ITEM_ICON_FADE.premultipliedTint(color, ((GuiItemRenderStateAlpha) (Object) itemState).alumite$getAlpha());
    }

    @Inject(method = "prepare", at = @At("HEAD"))
    private void alumite$beginPrepare(CallbackInfo callbackInfo) {
        alumite$prepareToken = ALUMITE$PREPARE_SECTION.begin();
    }

    @Inject(method = "prepare", at = @At("RETURN"))
    private void alumite$endPrepare(CallbackInfo callbackInfo) {
        ALUMITE$PREPARE_SECTION.end(alumite$prepareToken);
    }
}

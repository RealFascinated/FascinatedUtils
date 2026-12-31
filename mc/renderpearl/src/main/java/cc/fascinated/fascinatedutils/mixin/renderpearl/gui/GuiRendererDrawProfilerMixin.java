package cc.fascinated.fascinatedutils.mixin.renderpearl.gui;

import cc.fascinated.fascinatedutils.debug.HudFrameProfiler;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.gui.render.GuiRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Times each GUI draw call inside {@code GuiRenderer.executeDrawRange} for the HUD frame profiler. Kept apart from
 * the shared GUI mixin because the {@code executeDraw} descriptor names a {@code RenderPass} type that differs
 * between the blaze3d and renderpearl Minecraft builds.
 */
@Mixin(GuiRenderer.class)
public abstract class GuiRendererDrawProfilerMixin {
    @Inject(method = "executeDrawRange", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/render/GuiRenderer;executeDraw(Lnet/minecraft/client/gui/render/GuiRenderer$Draw;Lcom/mojang/renderpearl/api/commands/RenderPass;)V"))
    private void alumite$beforeDraw(CallbackInfo callbackInfo, @Local(ordinal = 2) int drawIndex) {
        if (HudFrameProfiler.INSTANCE.isMeasuring()) {
            HudFrameProfiler.INSTANCE.onDrawStart(drawIndex);
        }
    }

    @Inject(method = "executeDrawRange", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/render/GuiRenderer;executeDraw(Lnet/minecraft/client/gui/render/GuiRenderer$Draw;Lcom/mojang/renderpearl/api/commands/RenderPass;)V", shift = At.Shift.AFTER))
    private void alumite$afterDraw(CallbackInfo callbackInfo, @Local(ordinal = 2) int drawIndex) {
        if (HudFrameProfiler.INSTANCE.isMeasuring()) {
            HudFrameProfiler.INSTANCE.onDrawEnd(drawIndex);
        }
    }
}

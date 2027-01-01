package cc.fascinated.fascinatedutils.mixin.drawprofiler.gui;

import cc.fascinated.fascinatedutils.debug.HudFrameProfiler;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.gui.render.GuiRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Times each GUI draw call inside {@code GuiRenderer.executeDrawRange} for the HUD frame profiler. The 26.1.2 renderer
 * has no staged buffers, so this hook lives with the version rather than in the shared GUI mixins.
 */
@Mixin(GuiRenderer.class)
public abstract class GuiRendererDrawProfilerMixin {
    /**
     * Starts timing the draw at the loop index before it is submitted.
     *
     * @param callbackInfo mixin callback
     * @param drawIndex    index of the draw in the renderer's draw list
     */
    @Inject(method = "executeDrawRange", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/render/GuiRenderer;executeDraw(Lnet/minecraft/client/gui/render/GuiRenderer$Draw;Lcom/mojang/blaze3d/systems/RenderPass;Lcom/mojang/blaze3d/buffers/GpuBuffer;Lcom/mojang/blaze3d/vertex/VertexFormat$IndexType;)V"))
    private void alumite$beforeDraw(CallbackInfo callbackInfo, @Local(ordinal = 0) int drawIndex) {
        if (HudFrameProfiler.INSTANCE.isMeasuring()) {
            HudFrameProfiler.INSTANCE.onDrawStart(drawIndex);
        }
    }

    /**
     * Stops timing the draw after it was submitted.
     *
     * @param callbackInfo mixin callback
     * @param drawIndex    index of the draw in the renderer's draw list
     */
    @Inject(method = "executeDrawRange", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/render/GuiRenderer;executeDraw(Lnet/minecraft/client/gui/render/GuiRenderer$Draw;Lcom/mojang/blaze3d/systems/RenderPass;Lcom/mojang/blaze3d/buffers/GpuBuffer;Lcom/mojang/blaze3d/vertex/VertexFormat$IndexType;)V", shift = At.Shift.AFTER))
    private void alumite$afterDraw(CallbackInfo callbackInfo, @Local(ordinal = 0) int drawIndex) {
        if (HudFrameProfiler.INSTANCE.isMeasuring()) {
            HudFrameProfiler.INSTANCE.onDrawEnd(drawIndex);
        }
    }
}

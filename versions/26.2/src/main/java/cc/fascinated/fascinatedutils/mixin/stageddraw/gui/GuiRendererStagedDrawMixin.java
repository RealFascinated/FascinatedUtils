package cc.fascinated.fascinatedutils.mixin.stageddraw.gui;

import cc.fascinated.fascinatedutils.debug.HudFrameProfiler;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.StagedVertexBuffer;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Starts a new staged draw whenever the profiled HUD and vanilla elements switch, so their draws stay separate in the
 * frame profile. Only the staged-buffer GUI renderers (26.2 and later) merge consecutive elements into one draw; the
 * 26.1.2 renderer records one draw per mesh and has no such merge state.
 */
@Mixin(GuiRenderer.class)
public abstract class GuiRendererStagedDrawMixin {
    @Shadow
    private StagedVertexBuffer.Draw previousDraw;

    @Unique
    private boolean alumite$currentMeshHud;

    /**
     * Resets the HUD ownership of the mesh being built at the start of each element pass.
     *
     * @param callbackInfo mixin callback
     */
    @Inject(method = "addElementsToMeshes", at = @At("HEAD"))
    private void alumite$resetMeshOwner(CallbackInfo callbackInfo) {
        alumite$currentMeshHud = false;
    }

    /**
     * Drops the merge state when a profiled element changes between HUD and vanilla ownership.
     *
     * @param elementState the element about to be turned into vertices
     * @param callbackInfo mixin callback
     */
    @Inject(method = "addElementToMesh", at = @At("HEAD"))
    private void alumite$splitDrawOnHudChange(GuiElementRenderState elementState, CallbackInfo callbackInfo) {
        HudFrameProfiler profiler = HudFrameProfiler.INSTANCE;
        if (!profiler.isMeasuring()) {
            return;
        }
        boolean hudElement = profiler.isHudElement(elementState);
        if (hudElement != alumite$currentMeshHud) {
            previousDraw = null;
            alumite$currentMeshHud = hudElement;
        }
    }
}

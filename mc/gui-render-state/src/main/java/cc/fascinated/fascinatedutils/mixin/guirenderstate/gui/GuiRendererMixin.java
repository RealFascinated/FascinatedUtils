package cc.fascinated.fascinatedutils.mixin.guirenderstate.gui;

import cc.fascinated.fascinatedutils.debug.HudFrameProfiler;
import cc.fascinated.fascinatedutils.debug.perf.core.PerfProbe;
import cc.fascinated.fascinatedutils.mixininterface.GuiItemRenderStateAlpha;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.List;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.StagedVertexBuffer;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.renderer.state.gui.GuiItemRenderState;
import net.minecraft.client.renderer.state.gui.GuiTextRenderState;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import net.minecraft.client.gui.render.GuiItemAtlas;
import org.apache.commons.lang3.mutable.MutableBoolean;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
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
    private long alumite$prepareToken;
    @Unique
    private boolean alumite$currentMeshHud;
    @Unique
    private int alumite$uploadIndex;
    @Unique
    private long alumite$hudRunStart;
    @Unique
    private long alumite$stateStart;
    @Unique
    private long alumite$meshStart;

    @Shadow
    private StagedVertexBuffer.Draw previousDraw;
    @Shadow
    private List<?> draws;

    /**
     * Replaces the hardcoded white tint on item atlas blits with the alpha captured at submit time, so item icons fade
     * with the rest of the GUI. The blit pipeline is premultiplied, so every channel is scaled by the alpha.
     *
     * @param color     the vanilla tint (always opaque white)
     * @param itemState the item being blitted
     * @return the premultiplied tint for the item's alpha
     */
    @ModifyArg(method = "submitBlitFromItemAtlas", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/state/gui/BlitRenderState;<init>(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/client/gui/render/TextureSetup;Lorg/joml/Matrix3x2fc;IIIIFFFFILnet/minecraft/client/gui/navigation/ScreenRectangle;Lnet/minecraft/client/gui/navigation/ScreenRectangle;)V"), index = 11)
    private int alumite$fadeItemAtlasBlit(int color, @Local(argsOnly = true) GuiItemRenderState itemState) {
        float alpha = ((GuiItemRenderStateAlpha) (Object) itemState).alumite$getAlpha();
        if (alpha >= 1f) {
            return color;
        }
        int channel = Math.clamp(Mth.floor(alpha * 255f), 0, 255);
        return (channel << 24) | (channel << 16) | (channel << 8) | channel;
    }

    @Inject(method = "prepare", at = @At("HEAD"))
    private void alumite$beginHudPrepare(CallbackInfo callbackInfo) {
        alumite$prepareToken = ALUMITE$PREPARE_SECTION.begin();
        HudFrameProfiler.INSTANCE.beginPrepare();
    }

    @Inject(method = "prepare", at = @At("RETURN"))
    private void alumite$endPrepare(CallbackInfo callbackInfo) {
        ALUMITE$PREPARE_SECTION.end(alumite$prepareToken);
    }

    @Inject(method = "addElementsToMeshes", at = @At("HEAD"))
    private void alumite$resetMeshOwner(CallbackInfo callbackInfo) {
        alumite$currentMeshHud = false;
    }

    /**
     * While the HUD is profiled, keeps HUD elements and vanilla elements in separate meshes so the HUD's draws can be
     * told apart. The HUD owns its strata, so its elements are contiguous: the clock only runs from the first element of
     * a HUD run to the first vanilla element after it (or the end of the pass), never once per element.
     *
     * @param elementState the element about to be turned into vertices
     * @param callbackInfo mixin callback
     */
    @Inject(method = "addElementToMesh", at = @At("HEAD"))
    private void alumite$beginHudElement(GuiElementRenderState elementState, CallbackInfo callbackInfo) {
        HudFrameProfiler profiler = HudFrameProfiler.INSTANCE;
        if (!profiler.isMeasuring()) {
            return;
        }
        boolean hudElement = profiler.isHudElement(elementState);
        if (hudElement != alumite$currentMeshHud) {
            previousDraw = null;
            alumite$currentMeshHud = hudElement;
            if (!hudElement) {
                alumite$endHudRun();
            }
        }
        if (hudElement && alumite$hudRunStart == 0L) {
            alumite$hudRunStart = System.nanoTime();
        }
    }

    @Inject(method = "addElementsToMeshes", at = @At("RETURN"))
    private void alumite$endHudElements(CallbackInfo callbackInfo) {
        alumite$endHudRun();
    }

    @Unique
    private void alumite$endHudRun() {
        if (alumite$hudRunStart != 0L) {
            HudFrameProfiler.INSTANCE.addGuiPassNanos(System.nanoTime() - alumite$hudRunStart);
            alumite$hudRunStart = 0L;
        }
    }

    @Inject(method = "lambda$prepareText$0", at = @At("HEAD"))
    private void alumite$beginTextPrepare(GuiTextRenderState text, CallbackInfo callbackInfo) {
        alumite$stateStart = HudFrameProfiler.INSTANCE.beginStatePrepare(text);
    }

    @Inject(method = "lambda$prepareText$0", at = @At("RETURN"))
    private void alumite$endTextPrepare(GuiTextRenderState text, CallbackInfo callbackInfo) {
        HudFrameProfiler.INSTANCE.endStatePrepare(alumite$stateStart);
        alumite$stateStart = 0L;
    }

    @Inject(method = "lambda$prepareItemElements$0", at = @At("HEAD"))
    private void alumite$beginItemPrepare(MutableBoolean hasOversizedItems, GuiItemAtlas itemAtlas, GuiItemRenderState itemState, CallbackInfo callbackInfo) {
        alumite$stateStart = HudFrameProfiler.INSTANCE.beginStatePrepare(itemState);
    }

    @Inject(method = "lambda$prepareItemElements$0", at = @At("RETURN"))
    private void alumite$endItemPrepare(MutableBoolean hasOversizedItems, GuiItemAtlas itemAtlas, GuiItemRenderState itemState, CallbackInfo callbackInfo) {
        HudFrameProfiler.INSTANCE.endStatePrepare(alumite$stateStart);
        alumite$stateStart = 0L;
    }

    @Inject(method = "lambda$prepareItemElements$1", at = @At("HEAD"))
    private void alumite$beginOversizedItemPrepare(int guiScale, GuiItemRenderState itemState, CallbackInfo callbackInfo) {
        alumite$stateStart = HudFrameProfiler.INSTANCE.beginStatePrepare(itemState);
    }

    @Inject(method = "lambda$prepareItemElements$1", at = @At("RETURN"))
    private void alumite$endOversizedItemPrepare(int guiScale, GuiItemRenderState itemState, CallbackInfo callbackInfo) {
        HudFrameProfiler.INSTANCE.endStatePrepare(alumite$stateStart);
        alumite$stateStart = 0L;
    }

    @Inject(method = "lambda$preparePictureInPicture$0", at = @At("HEAD"))
    private void alumite$beginPipPrepare(int guiScale, PictureInPictureRenderState pipState, CallbackInfo callbackInfo) {
        alumite$stateStart = HudFrameProfiler.INSTANCE.beginStatePrepare(pipState);
    }

    @Inject(method = "lambda$preparePictureInPicture$0", at = @At("RETURN"))
    private void alumite$endPipPrepare(int guiScale, PictureInPictureRenderState pipState, CallbackInfo callbackInfo) {
        HudFrameProfiler.INSTANCE.endStatePrepare(alumite$stateStart);
        alumite$stateStart = 0L;
    }

    @Inject(method = "addElementToMesh", at = @At("RETURN"))
    private void alumite$noteDrawOwner(GuiElementRenderState elementState, CallbackInfo callbackInfo) {
        HudFrameProfiler profiler = HudFrameProfiler.INSTANCE;
        if (profiler.isMeasuring()) {
            profiler.onMeshRecorded(draws.size(), alumite$currentMeshHud);
        }
    }

    @Inject(method = "prepare", at = @At("RETURN"))
    private void alumite$endDrawRecording(CallbackInfo callbackInfo) {
        if (HudFrameProfiler.INSTANCE.isMeasuring()) {
            HudFrameProfiler.INSTANCE.onDrawsRecorded();
        }
    }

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

    @Inject(method = "render", at = @At("RETURN"))
    private void alumite$endHudPass(CallbackInfo callbackInfo) {
        HudFrameProfiler.INSTANCE.endGuiPass();
    }
}

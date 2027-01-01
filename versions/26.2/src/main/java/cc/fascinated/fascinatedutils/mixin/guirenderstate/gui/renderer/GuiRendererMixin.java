package cc.fascinated.fascinatedutils.mixin.guirenderstate.gui.renderer;

import cc.fascinated.fascinatedutils.debug.HudFrameProfiler;
import cc.fascinated.fascinatedutils.debug.HudMeshRunTimer;
import cc.fascinated.fascinatedutils.debug.perf.core.PerfProbe;
import cc.fascinated.fascinatedutils.mixininterface.render.GuiItemRenderStateAlpha;
import cc.fascinated.fascinatedutils.systems.itemicon.ItemIconFadeHooks;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.List;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.gui.render.GuiItemAtlas;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.renderer.state.gui.GuiItemRenderState;
import net.minecraft.client.renderer.state.gui.GuiTextRenderState;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import org.apache.commons.lang3.mutable.MutableBoolean;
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
    private static final ItemIconFadeHooks ALUMITE$ITEM_ICON_FADE = new ItemIconFadeHooks();
    @Unique
    private final HudMeshRunTimer alumite$hudMeshRunTimer = new HudMeshRunTimer();
    @Unique
    private long alumite$prepareToken;
    @Unique
    private long alumite$stateStart;

    @Shadow
    private List<?> draws;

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
        alumite$hudMeshRunTimer.resetMeshOwner();
    }

    /**
     * While the HUD is profiled, keeps HUD elements and vanilla elements in separate meshes so the HUD's draws can be
     * told apart, and times the HUD's runs.
     *
     * @param elementState the element about to be turned into vertices
     * @param callbackInfo mixin callback
     */
    @Inject(method = "addElementToMesh", at = @At("HEAD"))
    private void alumite$beginHudElement(GuiElementRenderState elementState, CallbackInfo callbackInfo) {
        alumite$hudMeshRunTimer.beginElement(elementState);
    }

    @Inject(method = "addElementsToMeshes", at = @At("RETURN"))
    private void alumite$endHudElements(CallbackInfo callbackInfo) {
        alumite$hudMeshRunTimer.endPass();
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
            profiler.onMeshRecorded(draws.size(), alumite$hudMeshRunTimer.isCurrentMeshHud());
        }
    }

    @Inject(method = "prepare", at = @At("RETURN"))
    private void alumite$endDrawRecording(CallbackInfo callbackInfo) {
        if (HudFrameProfiler.INSTANCE.isMeasuring()) {
            HudFrameProfiler.INSTANCE.onDrawsRecorded();
        }
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void alumite$endHudPass(CallbackInfo callbackInfo) {
        HudFrameProfiler.INSTANCE.endGuiPass();
    }
}

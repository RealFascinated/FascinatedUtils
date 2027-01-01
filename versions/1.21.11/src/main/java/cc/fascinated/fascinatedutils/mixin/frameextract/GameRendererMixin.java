package cc.fascinated.fascinatedutils.mixin.frameextract;

import cc.fascinated.fascinatedutils.platform.gui.screen.HostScreen;
import cc.fascinated.fascinatedutils.renderer.backdrop.BackdropBlur;
import cc.fascinated.fascinatedutils.renderer.Renderer2D;
import cc.fascinated.fascinatedutils.systems.frame.FrameHooks;
import cc.fascinated.fascinatedutils.systems.frame.OverlayPassHooks;
import com.mojang.blaze3d.resource.CrossFrameResourcePool;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.gui.render.state.GuiRenderState;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hooks the vanilla frame for the blur animation, the hurtcam cancel and the mod's GUI overlay pass.
 *
 * <p>On 1.21.11 the overlay pass is a second GUI render after vanilla's, so the blurred backdrop can sample the frame
 * vanilla has drawn. The overlays are submitted after vanilla's render, then the backdrop is rendered, then the queued
 * overlays are drawn.
 */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Unique
    private static final FrameHooks ALUMITE$FRAME_HOOKS = new FrameHooks();
    @Unique
    private static final OverlayPassHooks ALUMITE$OVERLAY_HOOKS = new OverlayPassHooks();

    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    @Final
    private GuiRenderer guiRenderer;

    @Shadow
    @Final
    private GuiRenderState guiRenderState;

    @Shadow
    @Final
    private CrossFrameResourcePool resourcePool;

    @Shadow
    @Final
    private FogRenderer fogRenderer;

    @Inject(method = "render(Lnet/minecraft/client/DeltaTracker;Z)V", at = @At("HEAD"))
    private void alumite$blurFrameBegin(DeltaTracker deltaTracker, boolean renderLevel, CallbackInfo callbackInfo) {
        ALUMITE$FRAME_HOOKS.beginBlurFrame();
    }

    @Inject(method = "render(Lnet/minecraft/client/DeltaTracker;Z)V", at = @At("RETURN"))
    private void alumite$blurFrameEnd(DeltaTracker deltaTracker, boolean renderLevel, CallbackInfo callbackInfo) {
        ALUMITE$FRAME_HOOKS.endBlurFrame(deltaTracker);
    }

    @Inject(method = "bobHurt", at = @At("HEAD"), cancellable = true)
    private void alumite$cancelHurtcamTilt(PoseStack poseStack, float partialTick, CallbackInfo callbackInfo) {
        if (ALUMITE$FRAME_HOOKS.cancelsHurtcamTilt()) {
            callbackInfo.cancel();
        }
    }

    /**
     * Submits the mod's overlays after vanilla's GUI has been drawn, then renders the backdrop and draws them in a second
     * GUI pass. The vanilla GUI state is reset by its render, so the second pass only carries the overlays.
     *
     * @param deltaTracker the frame's delta tracker
     * @param renderLevel  whether the world was rendered this frame
     * @param callbackInfo mixin callback
     */
    @Inject(method = "render(Lnet/minecraft/client/DeltaTracker;Z)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/render/GuiRenderer;render(Lcom/mojang/blaze3d/buffers/GpuBufferSlice;)V", shift = At.Shift.AFTER))
    private void alumite$renderOverlays(DeltaTracker deltaTracker, boolean renderLevel, CallbackInfo callbackInfo) {
        int mouseX = (int) minecraft.mouseHandler.getScaledXPos(minecraft.getWindow());
        int mouseY = (int) minecraft.mouseHandler.getScaledYPos(minecraft.getWindow());
        GuiGraphics drawContext = new GuiGraphics(minecraft, guiRenderState, mouseX, mouseY);
        float deltaSeconds = ALUMITE$OVERLAY_HOOKS.deltaSeconds(deltaTracker);
        ALUMITE$OVERLAY_HOOKS.countFrame();
        if (minecraft.screen instanceof HostScreen hostScreen) {
            hostScreen.renderCustom(drawContext, deltaSeconds);
        }
        Renderer2D toastCanvas = ALUMITE$OVERLAY_HOOKS.toastCanvas();
        toastCanvas.rebind(drawContext);
        ALUMITE$OVERLAY_HOOKS.renderToasts(toastCanvas, deltaSeconds);
        BackdropBlur.INSTANCE.renderIfRequested(minecraft.getMainRenderTarget(), this.resourcePool);
        if (alumite$hasQueuedGui(guiRenderState)) {
            GpuTexture depthTexture = minecraft.getMainRenderTarget().getDepthTexture();
            if (depthTexture != null) {
                RenderSystem.getDevice().createCommandEncoder().clearDepthTexture(depthTexture, 0.0);
            }
            guiRenderer.render(fogRenderer.getBuffer(FogRenderer.FogMode.NONE));
        }
    }

    /**
     * Reports whether anything was queued for this overlay pass, so an idle frame skips the depth clear and the GUI
     * render entirely.
     *
     * @param guiRenderState the render state the overlay pass filled
     * @return {@code true} if any element, text, item or picture-in-picture entry is queued
     */
    @Unique
    private static boolean alumite$hasQueuedGui(GuiRenderState guiRenderState) {
        boolean[] queued = new boolean[1];
        guiRenderState.forEachElement(element -> queued[0] = true, GuiRenderState.TraverseRange.ALL);
        guiRenderState.forEachText(text -> queued[0] = true);
        guiRenderState.forEachItem(item -> queued[0] = true);
        guiRenderState.forEachPictureInPicture(pip -> queued[0] = true);
        return queued[0];
    }
}

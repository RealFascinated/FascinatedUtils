package cc.fascinated.fascinatedutils.mixin.frameextract;

import cc.fascinated.fascinatedutils.debug.perf.core.PerfProbe;
import cc.fascinated.fascinatedutils.platform.gui.screen.HostScreen;
import cc.fascinated.fascinatedutils.renderer.Renderer2D;
import cc.fascinated.fascinatedutils.systems.frame.FrameHooks;
import cc.fascinated.fascinatedutils.systems.frame.OverlayPassHooks;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.gui.render.state.GuiRenderState;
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
 * <p>On 1.21.11 the overlay pass joins vanilla's GUI state instead of running a second GUI render: the mod's overlays are
 * submitted just before {@code GuiRenderer.render}, so they draw over the vanilla GUI in the same pass.
 */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Unique
    private static final PerfProbe.Section ALUMITE$OVERLAY_PASS = PerfProbe.INSTANCE.section("gui.overlay_pass");
    @Unique
    private static final PerfProbe.Section ALUMITE$FRAME_CPU = PerfProbe.INSTANCE.section("frame.cpu");
    @Unique
    private static final PerfProbe.Section ALUMITE$LEVEL_RENDER = PerfProbe.INSTANCE.section("level.render");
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

    @Unique
    private long alumite$frameStart;
    @Unique
    private long alumite$frameAllocStart;
    @Unique
    private long alumite$levelStart;

    @Inject(method = "render(Lnet/minecraft/client/DeltaTracker;Z)V", at = @At("HEAD"))
    private void alumite$frameBegin(DeltaTracker deltaTracker, boolean renderLevel, CallbackInfo callbackInfo) {
        PerfProbe.INSTANCE.markFrame();
        alumite$frameStart = PerfProbe.INSTANCE.begin();
        alumite$frameAllocStart = PerfProbe.INSTANCE.beginAllocation();
    }

    @Inject(method = "render(Lnet/minecraft/client/DeltaTracker;Z)V", at = @At("RETURN"))
    private void alumite$frameEnd(DeltaTracker deltaTracker, boolean renderLevel, CallbackInfo callbackInfo) {
        PerfProbe.INSTANCE.endFrameCpu(alumite$frameStart);
        ALUMITE$FRAME_CPU.endAllocation(alumite$frameAllocStart);
    }

    @Inject(method = "renderLevel(Lnet/minecraft/client/DeltaTracker;)V", at = @At("HEAD"))
    private void alumite$levelBegin(DeltaTracker deltaTracker, CallbackInfo callbackInfo) {
        alumite$levelStart = PerfProbe.INSTANCE.begin();
    }

    @Inject(method = "renderLevel(Lnet/minecraft/client/DeltaTracker;)V", at = @At("RETURN"))
    private void alumite$levelEnd(DeltaTracker deltaTracker, CallbackInfo callbackInfo) {
        ALUMITE$LEVEL_RENDER.end(alumite$levelStart);
    }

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
     * Submits the mod's overlays into this frame's GUI state, so they draw after vanilla's GUI and before the GUI is
     * rendered. Runs once per frame, when the vanilla GUI has been extracted.
     *
     * @param deltaTracker the frame's delta tracker
     * @param renderLevel  whether the world was rendered this frame
     * @param callbackInfo mixin callback
     */
    @Inject(method = "render(Lnet/minecraft/client/DeltaTracker;Z)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/render/GuiRenderer;render(Lcom/mojang/blaze3d/buffers/GpuBufferSlice;)V"))
    private void alumite$submitOverlays(DeltaTracker deltaTracker, boolean renderLevel, CallbackInfo callbackInfo) {
        long overlayStart = ALUMITE$OVERLAY_PASS.begin();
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
        ALUMITE$OVERLAY_PASS.end(overlayStart);
    }
}

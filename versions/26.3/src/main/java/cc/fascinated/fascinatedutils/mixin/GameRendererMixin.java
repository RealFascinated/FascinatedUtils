package cc.fascinated.fascinatedutils.mixin;

import cc.fascinated.fascinatedutils.platform.gui.MinecraftAsset;
import cc.fascinated.fascinatedutils.common.timing.FrameCounter;
import cc.fascinated.fascinatedutils.debug.perf.core.PerfProbe;
import cc.fascinated.fascinatedutils.gui.core.UiScale;
import cc.fascinated.fascinatedutils.gui.core.overlay.UiOverlays;
import cc.fascinated.fascinatedutils.gui.screens.WidgetScreen;
import cc.fascinated.fascinatedutils.gui.toast.ToastManager;
import cc.fascinated.fascinatedutils.systems.modules.Module;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.blur.BlurModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.hurtcam.HurtcamModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.vibrancy.VibrancyModule;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.textures.GpuTexture;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import cc.fascinated.fascinatedutils.renderer.Renderer2D;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.state.GameRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Optional;

/**
 * Hooks the vanilla frame for the blur animation, the hurtcam cancel, the perf probes and the mod's GUI overlay pass.
 */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Unique
    private static final PerfProbe.Section ALUMITE$OVERLAY_PASS = PerfProbe.INSTANCE.section("gui.overlay_pass");
    @Unique
    private static final PerfProbe.Section ALUMITE$FRAME_CPU = PerfProbe.INSTANCE.section("frame.cpu");
    @Unique
    private static final PerfProbe.Section ALUMITE$FRAME_EXTRACT = PerfProbe.INSTANCE.section("frame.extract");
    @Unique
    private static final PerfProbe.Section ALUMITE$LEVEL_RENDER = PerfProbe.INSTANCE.section("level.render");

    @Shadow
    @Final
    private GuiRenderer guiRenderer;

    @Unique
    private Renderer2D alumite$toastCanvas;

    @Unique
    private long alumite$frameStart;
    @Unique
    private long alumite$frameAllocStart;
    @Unique
    private long alumite$extractStart;
    @Unique
    private long alumite$levelStart;

    @Inject(method = "extract", at = @At("HEAD"))
    private void alumite$blurFrameBegin(DeltaTracker deltaTracker, boolean advanceGameTime, CallbackInfo callbackInfo) {
        BlurModule blurModule = ModuleRegistry.INSTANCE.getModule(BlurModule.class).orElse(null);
        if (blurModule != null) {
            blurModule.beginFrame();
        }
    }

    @Inject(method = "extract", at = @At("TAIL"))
    private void alumite$blurFrameEnd(DeltaTracker deltaTracker, boolean advanceGameTime, CallbackInfo callbackInfo) {
        BlurModule blurModule = ModuleRegistry.INSTANCE.getModule(BlurModule.class).orElse(null);
        if (blurModule != null) {
            blurModule.advanceAnimation(deltaTracker.getRealtimeDeltaTicks() / 20f);
        }
    }

    @Inject(method = "bobHurt", at = @At("HEAD"), cancellable = true)
    private void alumite$cancelHurtcamTilt(CameraRenderState cameraState, PoseStack poseStack, CallbackInfo callbackInfo) {
        Optional<HurtcamModule> module = ModuleRegistry.INSTANCE.getModule(HurtcamModule.class);
        if (module.isPresent()) {
            HurtcamModule hurtcamModule = module.get();
            if (hurtcamModule.isEnabled() && hurtcamModule.getCancelHurtcamAnimation().isEnabled()) {
                callbackInfo.cancel();
            }
        }
    }

    @Inject(method = "render", at = @At("HEAD"))
    private void alumite$frameBegin(CallbackInfo callbackInfo) {
        PerfProbe.INSTANCE.markFrame();
        alumite$frameStart = PerfProbe.INSTANCE.begin();
        alumite$frameAllocStart = PerfProbe.INSTANCE.beginAllocation();
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void alumite$frameEnd(CallbackInfo callbackInfo) {
        PerfProbe.INSTANCE.endFrameCpu(alumite$frameStart);
        ALUMITE$FRAME_CPU.endAllocation(alumite$frameAllocStart);
    }

    @Inject(method = "extract", at = @At("HEAD"))
    private void alumite$extractBegin(DeltaTracker deltaTracker, boolean advanceGameTime, CallbackInfo callbackInfo) {
        alumite$extractStart = PerfProbe.INSTANCE.begin();
    }

    @Inject(method = "extract", at = @At("RETURN"))
    private void alumite$extractEnd(DeltaTracker deltaTracker, boolean advanceGameTime, CallbackInfo callbackInfo) {
        ALUMITE$FRAME_EXTRACT.end(alumite$extractStart);
    }

    @Inject(method = "renderLevel", at = @At("HEAD"))
    private void alumite$levelBegin(CallbackInfo callbackInfo) {
        alumite$levelStart = PerfProbe.INSTANCE.begin();
    }

    @Inject(method = "renderLevel", at = @At("RETURN"))
    private void alumite$levelEnd(CallbackInfo callbackInfo) {
        ALUMITE$LEVEL_RENDER.end(alumite$levelStart);
    }

    @Unique
    private static final MinecraftAsset ALUMITE$VIBRANCY_EFFECT = new MinecraftAsset(VibrancyModule.POST_EFFECT_ID);

    @Inject(method = "update", at = @At("RETURN"))
    private void alumite$requestVibrancy(CallbackInfo callbackInfo) {
        if (ModuleRegistry.INSTANCE.getModule(VibrancyModule.class).filter(Module::isEnabled).isPresent()) {
            ((GameRenderer) (Object) this).getRequestedPostEffects().add(ALUMITE$VIBRANCY_EFFECT.identifier());
        }
    }

    @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/render/GuiRenderer;render()V", shift = At.Shift.AFTER))
    private void alumite$onRenderGui(CallbackInfo callbackInfo) {
        Minecraft minecraft = Minecraft.getInstance();
        DeltaTracker deltaTracker = minecraft.getDeltaTracker();
        long overlayStart = ALUMITE$OVERLAY_PASS.begin();
        FrameCounter.getInstance().onFrame();

        float uiWidth = UiScale.uiWidth();
        float uiHeight = UiScale.uiHeight();
        // Real-time delta: the game-time delta is 0 while a singleplayer game is paused, which froze toasts and animations.
        float deltaSeconds = deltaTracker.getRealtimeDeltaTicks() / 20f;
        int mouseX = (int) minecraft.mouseHandler.getScaledXPos(minecraft.getWindow());
        int mouseY = (int) minecraft.mouseHandler.getScaledYPos(minecraft.getWindow());

        GameRenderState gameRenderState = minecraft.gameRenderer.gameRenderState();
        GuiGraphicsExtractor drawContext = new GuiGraphicsExtractor(minecraft, gameRenderState.guiRenderState, mouseX, mouseY);

        if (minecraft.gui.screen() instanceof WidgetScreen widgetScreen) {
            int scale = minecraft.getWindow().getGuiScale();
            widgetScreen.renderCustom(drawContext, mouseX * scale, mouseY * scale, deltaTracker.getRealtimeDeltaTicks());
        }

        if (alumite$toastCanvas == null) {
            alumite$toastCanvas = new Renderer2D(UiOverlays.INSTANCE.getTextService());
        }
        alumite$toastCanvas.rebind(drawContext);
        ToastManager.INSTANCE.render(alumite$toastCanvas, uiWidth, uiHeight, UiScale.uiPointerX(), UiScale.uiPointerY(), deltaSeconds);
        // Every overlay has rendered this frame; input arriving before the next one sees them as live.
        UiOverlays.INSTANCE.endFrame();
        if (alumite$hasQueuedGui(gameRenderState.guiRenderState)) {
            GpuTexture depthTexture = minecraft.gameRenderer.mainRenderTarget().getDepthTexture();
            if (depthTexture != null) {
                RenderSystem.getDevice().createCommandEncoder().clearDepthTexture(depthTexture, 0.0);
            }
            guiRenderer.render();
        }
        ALUMITE$OVERLAY_PASS.end(overlayStart);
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

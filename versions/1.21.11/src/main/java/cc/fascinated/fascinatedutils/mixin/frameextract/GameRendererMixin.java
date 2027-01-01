package cc.fascinated.fascinatedutils.mixin.frameextract;

import cc.fascinated.fascinatedutils.client.runtime.AlumiteRuntime;
import cc.fascinated.fascinatedutils.common.timing.FrameCounter;
import cc.fascinated.fascinatedutils.platform.gui.screen.HostScreen;
import cc.fascinated.fascinatedutils.renderer.Renderer2D;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.blur.BlurModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.hurtcam.HurtcamModule;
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

import java.util.Optional;

/**
 * Hooks the vanilla frame for the blur animation, the hurtcam cancel and the mod's GUI overlay pass.
 *
 * <p>On 1.21.11 the overlay pass joins vanilla's GUI state instead of running a second GUI render: the mod's overlays are
 * submitted just before {@code GuiRenderer.render}, so they draw over the vanilla GUI in the same pass.
 */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {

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
    private Renderer2D alumite$toastCanvas;

    @Inject(method = "render(Lnet/minecraft/client/DeltaTracker;Z)V", at = @At("HEAD"))
    private void alumite$blurFrameBegin(DeltaTracker deltaTracker, boolean renderLevel, CallbackInfo callbackInfo) {
        BlurModule blurModule = ModuleRegistry.INSTANCE.getModule(BlurModule.class).orElse(null);
        if (blurModule != null) {
            blurModule.beginFrame();
        }
    }

    @Inject(method = "render(Lnet/minecraft/client/DeltaTracker;Z)V", at = @At("RETURN"))
    private void alumite$blurFrameEnd(DeltaTracker deltaTracker, boolean renderLevel, CallbackInfo callbackInfo) {
        BlurModule blurModule = ModuleRegistry.INSTANCE.getModule(BlurModule.class).orElse(null);
        if (blurModule != null) {
            blurModule.advanceAnimation(deltaTracker.getRealtimeDeltaTicks() / 20f);
        }
    }

    @Inject(method = "bobHurt", at = @At("HEAD"), cancellable = true)
    private void alumite$cancelHurtcamTilt(PoseStack poseStack, float partialTick, CallbackInfo callbackInfo) {
        Optional<HurtcamModule> module = ModuleRegistry.INSTANCE.getModule(HurtcamModule.class);
        if (module.isPresent()) {
            HurtcamModule hurtcamModule = module.get();
            if (hurtcamModule.isEnabled() && hurtcamModule.getCancelHurtcamAnimation().isEnabled()) {
                callbackInfo.cancel();
            }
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
        int mouseX = (int) minecraft.mouseHandler.getScaledXPos(minecraft.getWindow());
        int mouseY = (int) minecraft.mouseHandler.getScaledYPos(minecraft.getWindow());
        GuiGraphics drawContext = new GuiGraphics(minecraft, guiRenderState, mouseX, mouseY);
        // Real-time delta: the game-time delta is 0 while a singleplayer game is paused, which froze toasts and animations.
        float deltaSeconds = deltaTracker.getRealtimeDeltaTicks() / 20f;
        FrameCounter.getInstance().onFrame();
        if (minecraft.screen instanceof HostScreen hostScreen) {
            hostScreen.renderCustom(drawContext, deltaSeconds);
        }
        if (alumite$toastCanvas == null) {
            alumite$toastCanvas = new Renderer2D(AlumiteRuntime.INSTANCE.getTextService());
        }
        alumite$toastCanvas.rebind(drawContext);
        AlumiteRuntime.INSTANCE.getToastManager().render(alumite$toastCanvas, AlumiteRuntime.INSTANCE.getUiScale().uiWidth(), AlumiteRuntime.INSTANCE.getUiScale().uiHeight(), AlumiteRuntime.INSTANCE.getUiScale().uiPointerX(), AlumiteRuntime.INSTANCE.getUiScale().uiPointerY(), deltaSeconds);
        // Every overlay has rendered this frame; input arriving before the next one sees them as live.
        AlumiteRuntime.INSTANCE.getUiOverlays().endFrame();
    }
}

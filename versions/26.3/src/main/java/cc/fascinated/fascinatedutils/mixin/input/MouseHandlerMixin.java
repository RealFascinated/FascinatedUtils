package cc.fascinated.fascinatedutils.mixin.input;

import cc.fascinated.fascinatedutils.client.AlumiteRuntime;
import cc.fascinated.fascinatedutils.platform.input.InputBinding;
import cc.fascinated.fascinatedutils.platform.input.MinecraftInput;
import cc.fascinated.fascinatedutils.platform.input.PointerButton;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import cc.fascinated.fascinatedutils.debug.perf.run.PerfScreenshots;
import cc.fascinated.fascinatedutils.event.FascinatedEventBus;
import cc.fascinated.fascinatedutils.event.impl.mouse.MouseClickEvent;
import cc.fascinated.fascinatedutils.event.impl.mouse.MouseScrollEvent;
import cc.fascinated.fascinatedutils.systems.modules.Module;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.freelook.FreelookModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.zoom.ZoomModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {

    @Inject(method = {
        "getScaledXPos(Lcom/mojang/blaze3d/platform/Window;)D",
        "getScaledYPos(Lcom/mojang/blaze3d/platform/Window;)D"
    }, at = @At("HEAD"), cancellable = true)
    private void alumite$useOffScreenShotPointer(Window window, CallbackInfoReturnable<Double> callbackInfo) {
        if (PerfScreenshots.INSTANCE.isEnabled()) {
            callbackInfo.setReturnValue(-1.0);
        }
    }

    @Inject(method = "onButton", at = @At("HEAD"), cancellable = true)
    private void alumite$onButton(long handle, MouseButtonInfo rawButtonInfo, int action, CallbackInfo callbackInfo) {
        if (!alumite$isClientWindow(handle)) {
            return;
        }
        int nativeButton = rawButtonInfo.button();
        PointerButton button = MinecraftInput.pointerButton(nativeButton);
        boolean pressed = action == InputConstants.PRESS;
        // Overlays sit above the game and every screen, so they see the button first.
        if (nativeButton >= 0 && nativeButton < 32 && (pressed || action == InputConstants.RELEASE)) {
            InputBinding binding = MinecraftInput.mouseBinding(nativeButton);
            if (AlumiteRuntime.INSTANCE.getUiOverlays().dispatchMouseButton(button, binding, pressed)) {
                callbackInfo.cancel();
                return;
            }
        }
        MouseClickEvent event = new MouseClickEvent(handle, button, pressed);
        FascinatedEventBus.INSTANCE.postCancellable(event);
        if (event.isCancelled()) {
            callbackInfo.cancel();
        }
    }

    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void alumite$onScroll(long handle, double xoffset, double yoffset, CallbackInfo callbackInfo) {
        if (!alumite$isClientWindow(handle)) {
            return;
        }
        if (AlumiteRuntime.INSTANCE.getUiOverlays().dispatchScroll((float) yoffset)) {
            callbackInfo.cancel();
            return;
        }
        MouseScrollEvent event = new MouseScrollEvent(handle, xoffset, yoffset);
        FascinatedEventBus.INSTANCE.postCancellable(event);
        if (event.isCancelled()) {
            callbackInfo.cancel();
        }
    }

    /**
     * Applies freelook first so it records the raw mouse delta, then zoom scales whatever is left for the player look.
     */
    @ModifyArgs(method = "turnPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
    private void alumite$modifyTurn(Args args) {
        FreelookModule freelookModule = ModuleRegistry.INSTANCE.getModule(FreelookModule.class).filter(Module::isEnabled).filter(FreelookModule::isFreelookActive).orElse(null);
        if (freelookModule != null) {
            double deltaX = args.get(0);
            double deltaY = args.get(1);
            freelookModule.addMouseDelta(deltaX, deltaY);
            args.set(0, 0.0);
            args.set(1, 0.0);
        }
        float zoomFactor = ModuleRegistry.INSTANCE.getModule(ZoomModule.class).filter(Module::isEnabled).map(ZoomModule::zoomMouseLookScale).orElse(1f);
        if (zoomFactor >= 1f - 1e-4f) {
            return;
        }
        args.set(0, (Double) args.get(0) * zoomFactor);
        args.set(1, (Double) args.get(1) * zoomFactor);
    }

    @Unique
    private static boolean alumite$isClientWindow(long handle) {
        return handle == Minecraft.getInstance().getWindow().handle();
    }
}

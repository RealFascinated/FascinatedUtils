package cc.fascinated.fascinatedutils.mixin.screenextract.disconnect;

import cc.fascinated.fascinatedutils.systems.disconnect.DisconnectScreenHooks;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DisconnectedScreen.class)
public abstract class DisconnectedScreenMixin {
    @Unique
    private static final DisconnectScreenHooks ALUMITE$DISCONNECT_SCREEN = new DisconnectScreenHooks();

    @Shadow
    @Final
    @Mutable
    private LinearLayout layout;

    @Inject(method = "init", at = @At("HEAD"))
    private void alumite$resetLayout(CallbackInfo callbackInfo) {
        // The layout only appends children, so a rebuild must start from an empty layout or the widgets of the last layout stay.
        layout = LinearLayout.vertical();
    }

    @ModifyArg(method = "init", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/MultiLineTextWidget;<init>(Lnet/minecraft/network/chat/Component;Lnet/minecraft/client/gui/Font;)V"), index = 0)
    private Component alumite$translateDisconnectReason(Component reason) {
        return ALUMITE$DISCONNECT_SCREEN.translatedReason((Screen) (Object) this, reason, () -> ((ScreenRebuildWidgetsInvoker) (Object) this).alumite$rebuildWidgets());
    }
}

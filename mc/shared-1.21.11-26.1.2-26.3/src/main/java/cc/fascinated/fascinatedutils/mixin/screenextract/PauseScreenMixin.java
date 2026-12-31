package cc.fascinated.fascinatedutils.mixin.screenextract;

import cc.fascinated.fascinatedutils.platform.gui.screen.GuiScreens;
import cc.fascinated.fascinatedutils.client.runtime.AlumiteRuntime;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

/**
 * Adds the server list row to the pause menu, and wraps the disconnect button in a confirm step.
 */
@Mixin(PauseScreen.class)
public abstract class PauseScreenMixin {
    @Unique
    private boolean awaitingConfirm = false;

    @Inject(method = "createPauseMenu", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/chat/CommonComponents;disconnectButtonLabel(Z)Lnet/minecraft/network/chat/Component;", shift = At.Shift.BEFORE))
    private void alumite$addServerListRowBeforeDisconnect(CallbackInfo callbackInfo, @Local(ordinal = 0) GridLayout.RowHelper helper) {
        if (AlumiteRuntime.INSTANCE.getSettings().getShowServerListInPauseMenu().isEnabled()) {
            PauseScreen self = (PauseScreen) (Object) this;
            Minecraft client = Minecraft.getInstance();
            helper.addChild(Button.builder(Component.translatable("alumite.setting.pause_menu.server_list"), button -> GuiScreens.setCurrentScreen(new JoinMultiplayerScreen(self))).width(204).build(), 2);
        }
    }

    /**
     * Gives the disconnect button a two-press confirmation by wrapping its press handler when the button is built. The second
     * builder call in {@code createPauseMenu} is the disconnect button; the first is return to game.
     *
     * @param args the builder arguments: the label at index 0 and the press handler at index 1
     */
    @ModifyArgs(method = "createPauseMenu", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/Button;builder(Lnet/minecraft/network/chat/Component;Lnet/minecraft/client/gui/components/Button$OnPress;)Lnet/minecraft/client/gui/components/Button$Builder;", ordinal = 1))
    private void alumite$wrapDisconnectWithConfirm(Args args) {
        if (!AlumiteRuntime.INSTANCE.getSettings().getConfirmDisconnect().isEnabled() || Minecraft.getInstance().hasSingleplayerServer()) {
            return;
        }

        Component originalLabel = args.get(0);
        Button.OnPress original = args.get(1);
        args.set(1, (Button.OnPress) button -> {
            if (!this.awaitingConfirm) {
                this.awaitingConfirm = true;
                button.setMessage(Component.translatable("alumite.confirm_disconnect").withColor(0xFF5555));
                return;
            }
            button.setMessage(originalLabel);
            this.awaitingConfirm = false;
            original.onPress(button);
        });
    }

    @Inject(method = "createPauseMenu", at = @At("RETURN"))
    private void alumite$resetDisconnectConfirm(CallbackInfo callbackInfo) {
        // The pause menu is rebuilt on resize and gets a fresh button label, so a pending confirmation must not survive.
        this.awaitingConfirm = false;
    }
}

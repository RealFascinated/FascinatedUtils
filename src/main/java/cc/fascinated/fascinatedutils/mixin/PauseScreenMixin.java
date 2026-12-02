package cc.fascinated.fascinatedutils.mixin;

import cc.fascinated.fascinatedutils.gui.screens.impl.ActionsOverlay;
import cc.fascinated.fascinatedutils.systems.settings.Settings;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Field;

/**
 * Adds the server list row and the actions overlay to the pause menu, and wraps the disconnect button in a confirm step.
 */
@Mixin(PauseScreen.class)
public abstract class PauseScreenMixin {
    @Shadow
    private @Nullable Button disconnectButton;

    @Unique
    private boolean awaitingConfirm = false;

    @Inject(method = "createPauseMenu", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/chat/CommonComponents;disconnectButtonLabel(Z)Lnet/minecraft/network/chat/Component;", shift = At.Shift.BEFORE))
    private void alumite$addServerListRowBeforeDisconnect(CallbackInfo callbackInfo, @Local(ordinal = 0) GridLayout.RowHelper helper) {
        if (Settings.INSTANCE.getShowServerListInPauseMenu().isEnabled()) {
            PauseScreen self = (PauseScreen) (Object) this;
            Minecraft client = Minecraft.getInstance();
            helper.addChild(Button.builder(Component.translatable("alumite.setting.pause_menu.server_list"), button -> client.gui.setScreen(new JoinMultiplayerScreen(self))).width(204).build(), 2);
        }
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void alumite$drawPauseMenuOverlay(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, CallbackInfo callbackInfo) {
        ActionsOverlay.INSTANCE.render(graphics);
    }

    @Inject(method = "createPauseMenu", at = @At("RETURN"))
    private void alumite$wrapDisconnectWithConfirm(CallbackInfo callbackInfo) {
        // The pause menu is rebuilt on resize and gets a fresh button label, so a pending confirmation must not survive.
        this.awaitingConfirm = false;
        if (!Settings.INSTANCE.getConfirmDisconnect().isEnabled() || Minecraft.getInstance().hasSingleplayerServer() || this.disconnectButton == null) {
            return;
        }

        try {
            Field onPressField = Button.class.getDeclaredField("onPress");
            onPressField.setAccessible(true);

            Button.OnPress original = (Button.OnPress) onPressField.get(this.disconnectButton);
            Component originalLabel = this.disconnectButton.getMessage();

            onPressField.set(this.disconnectButton, (Button.OnPress) button -> {
                if (!this.awaitingConfirm) {
                    this.awaitingConfirm = true;
                    button.setMessage(Component.translatable("alumite.confirm_disconnect").withColor(0xFF5555));
                    return;
                }
                button.setMessage(originalLabel);
                this.awaitingConfirm = false;
                original.onPress(button);
            });
        } catch (ReflectiveOperationException exception) {
            throw new RuntimeException("Failed to wrap disconnect button", exception);
        }
    }
}

package cc.fascinated.fascinatedutils.mixin.screenextract;

import cc.fascinated.fascinatedutils.systems.pausemenu.PauseMenuHooks;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.screens.PauseScreen;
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
    private final PauseMenuHooks alumite$pauseMenuHooks = new PauseMenuHooks();

    @Inject(method = "createPauseMenu", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/chat/CommonComponents;disconnectButtonLabel(Z)Lnet/minecraft/network/chat/Component;", shift = At.Shift.BEFORE))
    private void alumite$addServerListRowBeforeDisconnect(CallbackInfo callbackInfo, @Local(ordinal = 0) GridLayout.RowHelper helper) {
        alumite$pauseMenuHooks.addServerListRow(helper, (PauseScreen) (Object) this);
    }

    /**
     * Gives the disconnect button a two-press confirmation by wrapping its press handler when the button is built. The second
     * builder call in {@code createPauseMenu} is the disconnect button; the first is return to game.
     *
     * @param args the constructor arguments: the label at index 2 and the press handler at index 3
     */
    @ModifyArgs(method = "createPauseMenu", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/reporting/DraftIconButton;<init>(IILnet/minecraft/network/chat/Component;Lnet/minecraft/client/gui/components/Button$OnPress;Lnet/minecraft/client/gui/components/Tooltip;Ljava/util/function/Predicate;)V"))
    private void alumite$wrapDisconnectWithConfirm(Args args) {
        alumite$pauseMenuHooks.wrapDisconnectWithConfirm(args, 2);
    }

    @Inject(method = "createPauseMenu", at = @At("RETURN"))
    private void alumite$resetDisconnectConfirm(CallbackInfo callbackInfo) {
        alumite$pauseMenuHooks.resetDisconnectConfirm();
    }
}

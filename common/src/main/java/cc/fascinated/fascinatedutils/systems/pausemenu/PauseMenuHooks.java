package cc.fascinated.fascinatedutils.systems.pausemenu;

import cc.fascinated.fascinatedutils.client.runtime.AlumiteRuntime;
import cc.fascinated.fascinatedutils.platform.gui.screen.GuiScreens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

/**
 * The pause menu additions: the server list row and the two-press disconnect confirmation. The pause screen mixin only
 * hooks the vanilla menu build and delegates here, so the behaviour is written once for every game version. Each pause
 * screen owns one instance because the confirmation is pending state of that screen.
 */
public class PauseMenuHooks {
    private static final int SERVER_LIST_BUTTON_WIDTH = 204;

    private boolean awaitingConfirm = false;

    /**
     * Adds the server list button to the pause menu when the pause menu setting enables it.
     *
     * @param helper the row helper of the pause menu layout the button is added to
     * @param screen the pause screen the button opens the server list from
     */
    public void addServerListRow(GridLayout.RowHelper helper, PauseScreen screen) {
        if (!AlumiteRuntime.INSTANCE.getSettings().getShowServerListInPauseMenu().isEnabled()) {
            return;
        }
        helper.addChild(Button.builder(Component.translatable("alumite.setting.pause_menu.server_list"), button -> GuiScreens.setCurrentScreen(new JoinMultiplayerScreen(screen))).width(SERVER_LIST_BUTTON_WIDTH).build(), 2);
    }

    /**
     * Wraps the disconnect button's press handler in a two-press confirmation when the confirm setting is on and the
     * game is connected to a remote server. The first press relabels the button, the second press disconnects.
     *
     * @param args       the arguments of the disconnect button's construction
     * @param labelIndex the index of the button label argument; the press handler is the argument after it
     */
    public void wrapDisconnectWithConfirm(Args args, int labelIndex) {
        if (!AlumiteRuntime.INSTANCE.getSettings().getConfirmDisconnect().isEnabled() || Minecraft.getInstance().hasSingleplayerServer()) {
            return;
        }

        Component originalLabel = args.get(labelIndex);
        Button.OnPress original = args.get(labelIndex + 1);
        args.set(labelIndex + 1, (Button.OnPress) button -> {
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

    /**
     * Clears a pending disconnect confirmation. The pause menu is rebuilt on resize and gets a fresh button label, so a
     * pending confirmation must not survive the rebuild.
     */
    public void resetDisconnectConfirm() {
        this.awaitingConfirm = false;
    }
}

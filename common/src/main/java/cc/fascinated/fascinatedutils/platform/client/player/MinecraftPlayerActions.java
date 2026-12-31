package cc.fascinated.fascinatedutils.platform.client.player;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.LocalPlayer;

/**
 * Sends chat and commands through the vanilla local player's connection, and edits the sprint and sneak toggle
 * options. Callers run it on the client thread.
 */
public class MinecraftPlayerActions implements PlayerActions {

    @Override
    public boolean toggleSprint() {
        return Minecraft.getInstance().options.toggleSprint().get();
    }

    @Override
    public void setToggleSprint(boolean enabled) {
        Options options = Minecraft.getInstance().options;
        options.toggleSprint().set(enabled);
        options.save();
    }

    @Override
    public boolean toggleSneak() {
        return Minecraft.getInstance().options.toggleCrouch().get();
    }

    @Override
    public void setToggleSneak(boolean enabled) {
        Options options = Minecraft.getInstance().options;
        options.toggleCrouch().set(enabled);
        options.save();
    }

    @Override
    public void sendCommand(String command) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        player.connection.sendCommand(command);
    }

    @Override
    public void sendChat(String message) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        player.connection.sendChat(message);
    }
}

package cc.fascinated.fascinatedutils.platform.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

/**
 * Sends chat and commands through the vanilla local player's connection. Callers run it on the client thread.
 */
public class MinecraftPlayerActions implements PlayerActions {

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

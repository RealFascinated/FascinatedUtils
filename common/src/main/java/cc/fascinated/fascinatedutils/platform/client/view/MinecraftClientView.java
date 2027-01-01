package cc.fascinated.fascinatedutils.platform.client.view;

import cc.fascinated.fascinatedutils.platform.gui.screen.GuiScreens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.player.LocalPlayer;

/**
 * Reads client, world and connection state from the vanilla client.
 */
public class MinecraftClientView implements ClientView {

    /** The connection most recently seen by {@link #connectionGeneration()}, shared by every view so each join counts once. */
    private static ClientPacketListener connectionSeen;
    private static int connectionCount;

    @Override
    public boolean inWorld() {
        return Minecraft.getInstance().level != null;
    }

    @Override
    public boolean isSingleplayer() {
        return Minecraft.getInstance().getSingleplayerServer() != null;
    }

    @Override
    public boolean isPaused() {
        return Minecraft.getInstance().isPaused();
    }

    @Override
    public boolean screenOpen() {
        return GuiScreens.currentScreen() != null;
    }

    @Override
    public String serverAddress() {
        ServerData serverData = Minecraft.getInstance().getCurrentServer();
        return serverData != null && serverData.ip != null ? serverData.ip : "";
    }

    @Override
    public int pingMillis() {
        Minecraft minecraftClient = Minecraft.getInstance();
        LocalPlayer player = minecraftClient.player;
        ClientPacketListener connection = minecraftClient.getConnection();
        if (player == null || connection == null) {
            return 0;
        }
        PlayerInfo playerInfo = connection.getPlayerInfo(player.getUUID());
        return playerInfo != null ? playerInfo.getLatency() : 0;
    }

    @Override
    public String serverBrand() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return "";
        }
        String serverBrand = player.connection.serverBrand();
        return serverBrand != null ? serverBrand : "";
    }

    @Override
    public int connectionGeneration() {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        if (connection == null) {
            connectionSeen = null;
            return 0;
        }
        if (connection != connectionSeen) {
            connectionSeen = connection;
            connectionCount++;
        }
        return connectionCount;
    }
}

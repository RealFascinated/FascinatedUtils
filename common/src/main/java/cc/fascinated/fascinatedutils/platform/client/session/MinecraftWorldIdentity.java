package cc.fascinated.fascinatedutils.platform.client.session;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.world.level.storage.LevelResource;

import java.net.SocketAddress;
import java.nio.file.Path;

/**
 * Identifies the vanilla world or server. Tracks the level, server data and connection so the generation changes exactly
 * when any of them is replaced.
 */
public class MinecraftWorldIdentity implements WorldIdentity {

    private ClientLevel trackedLevel;
    private ServerData trackedServerData;
    private ClientPacketListener trackedConnection;
    private int sessionGeneration;

    @Override
    public String worldKey() {
        Minecraft minecraftClient = Minecraft.getInstance();
        if (minecraftClient.getSingleplayerServer() != null) {
            Path saveFolder = minecraftClient.getSingleplayerServer().getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().getFileName();
            return "sp:" + (saveFolder != null ? saveFolder.toString() : minecraftClient.getSingleplayerServer().getWorldData().getLevelName());
        }
        ServerData serverData = minecraftClient.getCurrentServer();
        String address = serverData != null ? serverData.ip : null;
        if (address == null && minecraftClient.getConnection() != null) {
            SocketAddress remoteAddress = minecraftClient.getConnection().getConnection().getRemoteAddress();
            address = remoteAddress != null ? remoteAddress.toString() : null;
        }
        return "mp:" + (address != null ? address : "unknown");
    }

    @Override
    public int sessionGeneration() {
        Minecraft minecraftClient = Minecraft.getInstance();
        if (minecraftClient.level != trackedLevel || minecraftClient.getCurrentServer() != trackedServerData || minecraftClient.getConnection() != trackedConnection) {
            trackedLevel = minecraftClient.level;
            trackedServerData = minecraftClient.getCurrentServer();
            trackedConnection = minecraftClient.getConnection();
            sessionGeneration++;
        }
        return sessionGeneration;
    }

    @Override
    public String legacySingleplayerKey() {
        Minecraft minecraftClient = Minecraft.getInstance();
        if (minecraftClient.getSingleplayerServer() == null) {
            return "";
        }
        return "sp:" + minecraftClient.getSingleplayerServer().getWorldData().getLevelName();
    }
}

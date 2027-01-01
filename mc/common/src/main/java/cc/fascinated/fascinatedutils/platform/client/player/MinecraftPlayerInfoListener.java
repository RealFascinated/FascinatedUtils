package cc.fascinated.fascinatedutils.platform.client.player;

import cc.fascinated.fascinatedutils.event.impl.packet.PacketReceiveEvent;
import cc.fascinated.fascinatedutils.systems.modules.impl.mcutils.McUtilsModule;
import com.mojang.authlib.GameProfile;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;

/**
 * Reads player-list packets from the server and hands each named profile to the McUtils module.
 */
public class MinecraftPlayerInfoListener {
    private final McUtilsModule mcUtilsModule;

    /**
     * Creates a listener that forwards player-list entries to the given module.
     *
     * @param mcUtilsModule the module that collects player names for submission
     */
    public MinecraftPlayerInfoListener(McUtilsModule mcUtilsModule) {
        this.mcUtilsModule = mcUtilsModule;
    }

    @EventHandler
    private void onPacket(PacketReceiveEvent event) {
        if (!(event.packet() instanceof ClientboundPlayerInfoUpdatePacket infoUpdatePacket)) {
            return;
        }
        for (ClientboundPlayerInfoUpdatePacket.Entry entry : infoUpdatePacket.entries()) {
            GameProfile profile = entry.profile();
            if (profile == null) {
                continue;
            }
            mcUtilsModule.recordPlayerListEntry(profile.id(), profile.name());
        }
    }
}

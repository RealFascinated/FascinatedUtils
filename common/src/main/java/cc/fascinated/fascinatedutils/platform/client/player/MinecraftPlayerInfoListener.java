package cc.fascinated.fascinatedutils.platform.client.player;

import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.mcutils.McUtilsModule;
import com.mojang.authlib.GameProfile;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;

import java.util.Optional;

/**
 * Reads player-list packets from the server and hands each named profile to the McUtils module. The client packet
 * listener mixin calls this for every player-list update.
 */
public class MinecraftPlayerInfoListener {
    /**
     * Hands each named profile in a player-list update to the McUtils module, when the module is loaded.
     *
     * @param packet the player-list update the server sent, after vanilla has applied it
     */
    public void onPlayerInfoUpdate(ClientboundPlayerInfoUpdatePacket packet) {
        Optional<McUtilsModule> mcUtilsModule = ModuleRegistry.INSTANCE.getModule(McUtilsModule.class);
        if (mcUtilsModule.isEmpty()) {
            return;
        }
        for (ClientboundPlayerInfoUpdatePacket.Entry entry : packet.entries()) {
            GameProfile profile = entry.profile();
            if (profile == null) {
                continue;
            }
            mcUtilsModule.get().recordPlayerListEntry(profile.id(), profile.name());
        }
    }
}

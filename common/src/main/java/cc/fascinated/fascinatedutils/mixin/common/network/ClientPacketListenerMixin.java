package cc.fascinated.fascinatedutils.mixin.common.network;

import cc.fascinated.fascinatedutils.platform.client.player.MinecraftPlayerInfoListener;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Passes each player-list update to the player info listener once vanilla has applied it. Vanilla already runs this
 * handler on the game thread, so the listener needs no hand-off from the network thread.
 */
@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {
    @Unique
    private static final MinecraftPlayerInfoListener ALUMITE$PLAYER_INFO = new MinecraftPlayerInfoListener();

    @Inject(method = "handlePlayerInfoUpdate", at = @At("TAIL"))
    private void alumite$onPlayerInfoUpdate(ClientboundPlayerInfoUpdatePacket packet, CallbackInfo callbackInfo) {
        ALUMITE$PLAYER_INFO.onPlayerInfoUpdate(packet);
    }
}

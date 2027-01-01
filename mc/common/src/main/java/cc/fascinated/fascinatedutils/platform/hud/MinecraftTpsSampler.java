package cc.fascinated.fascinatedutils.platform.hud;

import cc.fascinated.fascinatedutils.event.impl.ClientTickEvent;
import cc.fascinated.fascinatedutils.systems.modules.impl.tps.TpsWidget;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;

/**
 * Feeds the TPS widget one sample per client tick, reading the loaded world and any integrated server from the game.
 */
public class MinecraftTpsSampler {
    private final TpsWidget tpsWidget;

    /**
     * Creates a sampler that records into the given widget.
     *
     * @param tpsWidget the widget that keeps the samples
     */
    public MinecraftTpsSampler(TpsWidget tpsWidget) {
        this.tpsWidget = tpsWidget;
    }

    @EventHandler
    private void alumite$onClientTick(ClientTickEvent event) {
        Minecraft minecraftClient = Minecraft.getInstance();
        boolean inWorld = minecraftClient.level != null;
        // The integrated server's mspt is only used while it reports a positive average; 0 means none.
        MinecraftServer integratedServer = minecraftClient.getSingleplayerServer();
        float integratedServerMspt = integratedServer == null ? 0f : integratedServer.getAverageTickTimeNanos() / 1_000_000f;
        long worldGameTime = inWorld ? minecraftClient.level.getGameTime() : 0L;
        tpsWidget.updateSamples(inWorld, integratedServerMspt, worldGameTime);
    }
}

package cc.fascinated.fascinatedutils.common.culling;

import net.minecraft.client.Minecraft;

/**
 * Reads the client state the cull threads gate on, so the cull classes receive suppliers and never the client itself.
 */
public class CullGameState {

    /**
     * Whether a level and a local player are loaded, the only state in which a cull pass has something to cull.
     *
     * @return true while the client is in a world
     */
    public boolean inWorld() {
        Minecraft client = Minecraft.getInstance();
        return client.level != null && client.player != null;
    }

    /**
     * Whether the game is paused. Culled flags are kept while paused because nothing moves.
     *
     * @return true while the game is paused
     */
    public boolean paused() {
        return Minecraft.getInstance().isPaused();
    }
}

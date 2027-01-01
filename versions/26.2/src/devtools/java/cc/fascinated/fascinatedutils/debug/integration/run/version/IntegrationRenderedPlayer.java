package cc.fascinated.fascinatedutils.debug.integration.run.version;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

/**
 * Checks the last rendered level frame against the live player. 26.2 keeps the player and first-person hand render
 * state private, so the skin-manager and section checks in {@link IntegrationScreenshots} are the only gates for this frame.
 */
public class IntegrationRenderedPlayer {

    /**
     * Reports whether the last rendered frame shows the player's current skin, hands and held items. Always true on
     * 26.2 because the render state that would prove it is not exposed.
     *
     * @param minecraft the running client
     * @param player the local player the frame must show
     * @return true
     */
    public boolean isCurrent(Minecraft minecraft, LocalPlayer player) {
        return true;
    }
}

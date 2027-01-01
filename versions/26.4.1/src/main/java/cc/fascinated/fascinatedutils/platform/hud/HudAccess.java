package cc.fascinated.fascinatedutils.platform.hud;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.client.gui.components.ChatComponent;

/**
 * Reads the in-game HUD components through the accessors of Minecraft 26.4.1. Each version project has its own class
 * with the same methods, so shared code calls this class and never the vanilla accessors that moved between versions.
 */
public class HudAccess {
    /**
     * Returns the chat the HUD draws.
     *
     * @return the HUD chat component
     */
    public static ChatComponent chat() {
        return Minecraft.getInstance().gui.hud.getChat();
    }

    /**
     * Returns the boss bar overlay the HUD draws.
     *
     * @return the boss health overlay
     */
    public static BossHealthOverlay bossOverlay() {
        return Minecraft.getInstance().gui.hud.getBossOverlay();
    }
}

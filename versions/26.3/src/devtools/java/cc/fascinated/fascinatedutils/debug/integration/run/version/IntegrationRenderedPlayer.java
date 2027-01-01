package cc.fascinated.fascinatedutils.debug.integration.run.version;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.world.item.ItemStack;

/**
 * Checks the player and first-person hands of the last rendered level frame against the live player. This reads
 * render state that differs per Minecraft version, so each version project provides its own copy.
 */
public class IntegrationRenderedPlayer {

    /**
     * Reports whether the last rendered frame shows the player's current skin, hands and held items.
     *
     * @param minecraft the running client
     * @param player the local player the frame must show
     * @return true when the rendered frame matches the player
     */
    public boolean isCurrent(Minecraft minecraft, LocalPlayer player) {
        PlayerRenderState renderedPlayer = minecraft.gameRenderer.gameRenderState().levelRenderState.playerRenderState;
        if (!renderedPlayer.hasPlayer) {
            return true;
        }
        if (!player.getSkin().equals(renderedPlayer.avatarRenderState.skin)) {
            return false;
        }
        FirstPersonHandsAndItemsRenderState hands = renderedPlayer.firstPersonHandsAndItems;
        return hands.mainHandHeight == 1.0F && hands.oldMainHandHeight == 1.0F
            && hands.offHandHeight == 1.0F && hands.oldOffHandHeight == 1.0F
            && ItemStack.matches(hands.mainHandItem, player.getMainHandItem())
            && ItemStack.matches(hands.offHandItem, player.getOffhandItem());
    }
}

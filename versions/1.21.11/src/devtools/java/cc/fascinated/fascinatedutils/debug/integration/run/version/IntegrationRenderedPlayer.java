package cc.fascinated.fascinatedutils.debug.integration.run.version;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;

/**
 * Checks the player of the last rendered level frame against the live player. 1.21.11 has no per-level player render
 * state, so the avatar is found among the level's entity render states by entity id. The first-person hands are not
 * checked on this version because the 1.21.11 level state does not carry their render state.
 */
public class IntegrationRenderedPlayer {

    /**
     * Reports whether the last rendered frame shows the player's current skin.
     *
     * @param minecraft the running client
     * @param player the local player the frame must show
     * @return true when the rendered frame matches the player, or the player was not rendered in that frame
     */
    public boolean isCurrent(Minecraft minecraft, LocalPlayer player) {
        for (EntityRenderState entityRenderState : minecraft.gameRenderer.getLevelRenderState().entityRenderStates) {
            if (entityRenderState instanceof AvatarRenderState avatarRenderState && avatarRenderState.id == player.getId()) {
                return player.getSkin().equals(avatarRenderState.skin);
            }
        }
        return true;
    }
}

package cc.fascinated.fascinatedutils.debug.perf.run.version;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.EntityHitResult;

/**
 * Calls the perf harness makes into Minecraft that differ between version projects. Each version project provides its
 * own copy of this class, so the shared harness code calls one name whatever the version's API spells it.
 */
public class PerfVersionCalls {
    public static final PerfVersionCalls INSTANCE = new PerfVersionCalls();

    /**
     * Recomputes the GUI scale and lays the open screen out again, after the window size changed.
     *
     * @param minecraft the running client
     */
    public void resizeGui(Minecraft minecraft) {
        minecraft.resizeDisplay();
    }

    /**
     * Adds a system line to the chat HUD on the client only.
     *
     * @param chat the chat HUD
     * @param message the line to show
     */
    public void addSystemChatLine(ChatComponent chat, Component message) {
        chat.addMessage(message);
    }

    /**
     * Builds the settings of a creative, peaceful world with commands allowed, used for the perf worlds.
     *
     * @param worldName the folder name of the world
     * @return the settings to create the world with
     */
    public LevelSettings creativeWorldSettings(String worldName) {
        return new LevelSettings(worldName, GameType.CREATIVE, false, Difficulty.PEACEFUL, true, new GameRules(WorldDataConfiguration.DEFAULT.enabledFeatures()), WorldDataConfiguration.DEFAULT);
    }

    /**
     * Interacts with an entity at a hit location, the way a right click on the entity does.
     *
     * @param gameMode the client's game mode controller
     * @param player the local player
     * @param entity the entity to interact with
     * @param hitResult where the entity was hit
     * @param hand the hand that interacts
     * @return the result of the interaction
     */
    public InteractionResult interactAt(MultiPlayerGameMode gameMode, LocalPlayer player, Entity entity, EntityHitResult hitResult, InteractionHand hand) {
        return gameMode.interactAt(player, entity, hitResult, hand);
    }
}

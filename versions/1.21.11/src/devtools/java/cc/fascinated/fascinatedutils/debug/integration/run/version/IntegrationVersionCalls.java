package cc.fascinated.fascinatedutils.debug.integration.run.version;

import cc.fascinated.fascinatedutils.platform.input.binding.MinecraftInput;
import cc.fascinated.fascinatedutils.platform.input.key.Key;
import cc.fascinated.fascinatedutils.renderer.pipeline.FascinatedUiPipelines;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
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
 * Calls the integration harness makes into Minecraft that differ between version projects. Each version project provides its
 * own copy of this class, so the shared harness code calls one name whatever the version's API spells it.
 */
public class IntegrationVersionCalls {
    public static final IntegrationVersionCalls INSTANCE = new IntegrationVersionCalls();

    public void onScreenFrame(Screen screen, Runnable rendered) {
        ScreenEvents.afterRender(screen).register((renderedScreen, graphics, mouseX, mouseY, partialTick) -> rendered.run());
    }

    public BufferBuilder roundedBuffer(ByteBufferBuilder storage) {
        return new BufferBuilder(storage, VertexFormat.Mode.QUADS, FascinatedUiPipelines.ROUNDED_RECT_FORMAT);
    }

    public BufferBuilder glyphBuffer(ByteBufferBuilder storage) {
        return new BufferBuilder(storage, VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
    }

    public SimpleSoundInstance uiSound(Identifier sound) {
        return SimpleSoundInstance.forUI(BuiltInRegistries.SOUND_EVENT.getValue(sound), 1f);
    }

    public KeyEvent keyEvent(int physicalKey, int shortcut, int modifiers) {
        return new KeyEvent(physicalKey, shortcut, modifiers);
    }

    public KeyEvent escapeKey() {
        return keyEvent(InputConstants.KEY_ESCAPE, 0, 0);
    }

    public void verifyInput() {
        if (new MinecraftInput().keyPress(escapeKey()).key() != Key.ESCAPE) {
            throw new AssertionError("Escape did not map to the UI back action");
        }
    }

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
     * Builds the settings of a creative, peaceful world with commands allowed, used for the integration worlds.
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

package cc.fascinated.fascinatedutils.debug.integration.run.automation;

import cc.fascinated.fascinatedutils.common.setting.impl.BooleanSetting;
import cc.fascinated.fascinatedutils.debug.integration.IntegrationOut;
import cc.fascinated.fascinatedutils.debug.integration.run.version.IntegrationRenderedPlayer;
import cc.fascinated.fascinatedutils.debug.integration.run.version.IntegrationVersionCalls;
import cc.fascinated.fascinatedutils.platform.client.ClientAccess;
import cc.fascinated.fascinatedutils.platform.hud.HudAccess;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.chat.ChatModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Consumer;

/**
 * Saves one PNG of the game framebuffer per scene so the UI can be reviewed without a person at the keyboard.
 *
 * <p>JVM properties:
 * <ul>
 *   <li>{@code alumite.integration.shots=<dir>} turns the world run into a screenshot run: each scene is set up and settled,
 *       then saved as {@code <dir>/<scene id>.png}</li>
 *   <li>{@code alumite.integration.shots.size=<width>x<height>} (optional) sets the window size, e.g. {@code 1920x1080}</li>
 *   <li>{@code alumite.integration.shots.guiScale=<n>} (optional) forces the GUI scale so shots are comparable between runs</li>
 * </ul>
 */
public class IntegrationScreenshots {
    public static final IntegrationScreenshots INSTANCE = new IntegrationScreenshots();
    private static final List<String> SHOT_CHAT_LINES = List.of("Shot chat line one", "Shot chat line two", "Shot chat line three");
    private final IntegrationRenderedPlayer renderedPlayer = new IntegrationRenderedPlayer();

    /**
     * Reports whether the run was asked to take screenshots.
     *
     * @return true when {@code alumite.integration.shots} is set
     */
    public boolean isEnabled() {
        return System.getProperty("alumite.integration.shots") != null;
    }

    /**
     * Returns whether the world and local player are ready for a screenshot frame.
     *
     * @param minecraft the client to check
     * @return true when the player, rendered sections and skin are ready and no overlay covers the game
     */
    public boolean isFrameReady(Minecraft minecraft) {
        if (minecraft.level == null) {
            return !ClientAccess.hasOverlay();
        }
        LocalPlayer player = minecraft.player;
        if (player == null || ClientAccess.hasOverlay() || !minecraft.levelRenderer.hasRenderedAllSections()) {
            return false;
        }
        PlayerInfo playerInfo = player.connection.getPlayerInfo(player.getUUID());
        if (playerInfo == null || !minecraft.getSkinManager().get(playerInfo.getProfile()).isDone()) {
            return false;
        }

        return renderedPlayer.isCurrent(minecraft, player);
    }

    /**
     * Applies {@code alumite.integration.shots.size}. Runs well before {@link #applyGuiScale}, because Minecraft only allows a
     * GUI scale that fits the window and the new size takes effect on a later frame.
     *
     * @param minecraft the running client
     */
    public void applyWindowSize(Minecraft minecraft) {
        String size = System.getProperty("alumite.integration.shots.size");
        if (size != null) {
            String[] parts = size.split("x");
            minecraft.getWindow().setWindowed(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]));
        }
    }

    /**
     * Applies {@code alumite.integration.shots.guiScale} when it is set.
     *
     * @param minecraft the running client
     */
    public void applyGuiScale(Minecraft minecraft) {
        String guiScale = System.getProperty("alumite.integration.shots.guiScale");
        if (guiScale == null) {
            return;
        }
        minecraft.options.guiScale().set(Integer.parseInt(guiScale));
        IntegrationVersionCalls.INSTANCE.resizeGui(minecraft);
    }

    /**
     * Clears the chat and toasts, then writes fixed chat lines, so the overlays look the same in every capture. Command
     * feedback, scene messages and toasts (advancements, tutorial hints) would otherwise differ between runs.
     *
     * @param minecraft the running client
     */
    public void prepareOverlays(Minecraft minecraft) {
        ClientAccess.clearToasts();
        ChatComponent chat = HudAccess.chat();
        chat.clearMessages(true);
        // Chat timestamps show the wall clock, so they are switched off only while the fixed lines are added.
        BooleanSetting timestamps = ModuleRegistry.INSTANCE.getModule(ChatModule.class).orElseThrow().getSetting(BooleanSetting.class, "timestamps").orElseThrow();
        boolean previousTimestamps = timestamps.getValue();
        timestamps.setValue(false);
        try {
            SHOT_CHAT_LINES.forEach(line -> IntegrationVersionCalls.INSTANCE.addSystemChatLine(chat, Component.literal(line)));
        } finally {
            timestamps.setValue(previousTimestamps);
        }
    }

    /**
     * Grabs the last rendered frame and writes it to {@code <dir>/<sceneId>.png}.
     *
     * @param minecraft the running client
     * @param sceneId   the scene being captured, used as the file name
     * @param onSaved   called once the file is written
     * @param onFailure called with the reason when the file could not be written
     */
    public void capture(Minecraft minecraft, String sceneId, Runnable onSaved, Consumer<String> onFailure) {
        Path file = Path.of(System.getProperty("alumite.integration.shots")).toAbsolutePath().resolve(sceneId + ".png");
        Screenshot.takeScreenshot(ClientAccess.mainRenderTarget(), image -> {
            try (image) {
                Files.createDirectories(file.getParent());
                image.writeToFile(file);
            } catch (IOException exception) {
                onFailure.accept("could not write " + file + ": " + exception);
                return;
            }
            IntegrationOut.INSTANCE.print("shot " + file + " window=" + minecraft.getWindow().getWidth() + "x" + minecraft.getWindow().getHeight() + " guiScale=" + minecraft.getWindow().getGuiScale() + " option=" + minecraft.options.guiScale().get());
            onSaved.run();
        });
    }
}

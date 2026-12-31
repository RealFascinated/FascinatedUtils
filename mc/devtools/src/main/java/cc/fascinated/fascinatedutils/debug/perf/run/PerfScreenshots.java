package cc.fascinated.fascinatedutils.debug.perf.run;

import cc.fascinated.fascinatedutils.platform.hud.HudAccess;
import cc.fascinated.fascinatedutils.common.setting.impl.BooleanSetting;
import cc.fascinated.fascinatedutils.debug.perf.PerfOut;
import cc.fascinated.fascinatedutils.debug.perf.PerfProperties;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.chat.ChatModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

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
 *   <li>{@code alumite.perf.shots=<dir>} turns the world run into a screenshot run: each scene is set up and settled,
 *       then saved as {@code <dir>/<scene id>.png} instead of being measured</li>
 *   <li>{@code alumite.perf.shots.size=<width>x<height>} (optional) sets the window size, e.g. {@code 1920x1080}</li>
 *   <li>{@code alumite.perf.shots.guiScale=<n>} (optional) forces the GUI scale so shots are comparable between runs</li>
 * </ul>
 */
public class PerfScreenshots {
    public static final PerfScreenshots INSTANCE = new PerfScreenshots();
    private static final List<String> SHOT_CHAT_LINES = List.of("Shot chat line one", "Shot chat line two", "Shot chat line three");

    /**
     * Reports whether the run was asked to take screenshots.
     *
     * @return true when {@code alumite.perf.shots} is set
     */
    public boolean isEnabled() {
        return System.getProperty(PerfProperties.SHOTS) != null;
    }

    boolean isFrameReady(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.gui.overlay() != null || !minecraft.levelRenderer.hasRenderedAllSections()) {
            return false;
        }
        PlayerInfo playerInfo = player.connection.getPlayerInfo(player.getUUID());
        if (playerInfo == null || !minecraft.getSkinManager().get(playerInfo.getProfile()).isDone()) {
            return false;
        }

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

    /**
     * Applies {@code alumite.perf.shots.size}. Runs well before {@link #applyGuiScale}, because Minecraft only allows a
     * GUI scale that fits the window and the new size takes effect on a later frame.
     *
     * @param minecraft the running client
     */
    public void applyWindowSize(Minecraft minecraft) {
        String size = System.getProperty(PerfProperties.SHOTS_SIZE);
        if (size != null) {
            String[] parts = size.split("x");
            minecraft.getWindow().setWindowed(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]));
        }
    }

    /**
     * Applies {@code alumite.perf.shots.guiScale} when it is set.
     *
     * @param minecraft the running client
     */
    public void applyGuiScale(Minecraft minecraft) {
        String guiScale = System.getProperty(PerfProperties.SHOTS_GUI_SCALE);
        if (guiScale == null) {
            return;
        }
        minecraft.options.guiScale().set(Integer.parseInt(guiScale));
        minecraft.resizeGui();
    }

    /**
     * Clears the chat and toasts, then writes fixed chat lines, so the overlays look the same in every capture. Command
     * feedback, scene messages and toasts (advancements, tutorial hints) would otherwise differ between runs.
     *
     * @param minecraft the running client
     */
    public void prepareOverlays(Minecraft minecraft) {
        minecraft.gui.toastManager().clear();
        ChatComponent chat = HudAccess.chat();
        chat.clearMessages(true);
        // Chat timestamps show the wall clock, so they are switched off only while the fixed lines are added.
        BooleanSetting timestamps = ModuleRegistry.INSTANCE.getModule(ChatModule.class).orElseThrow().getSetting(BooleanSetting.class, "timestamps").orElseThrow();
        boolean previousTimestamps = timestamps.getValue();
        timestamps.setValue(false);
        try {
            SHOT_CHAT_LINES.forEach(line -> chat.addClientSystemMessage(Component.literal(line)));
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
        Path file = Path.of(System.getProperty(PerfProperties.SHOTS)).toAbsolutePath().resolve(sceneId + ".png");
        Screenshot.takeScreenshot(minecraft.gameRenderer.mainRenderTarget(), image -> {
            try (image) {
                Files.createDirectories(file.getParent());
                image.writeToFile(file);
            } catch (IOException exception) {
                onFailure.accept("could not write " + file + ": " + exception);
                return;
            }
            PerfOut.INSTANCE.print("shot " + file + " window=" + minecraft.getWindow().getWidth() + "x" + minecraft.getWindow().getHeight() + " guiScale=" + minecraft.getWindow().getGuiScale() + " option=" + minecraft.options.guiScale().get());
            onSaved.run();
        });
    }
}

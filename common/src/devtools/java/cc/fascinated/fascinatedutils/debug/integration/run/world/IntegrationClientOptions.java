package cc.fascinated.fascinatedutils.debug.integration.run.world;

import cc.fascinated.fascinatedutils.client.runtime.AlumiteRuntime;
import cc.fascinated.fascinatedutils.debug.integration.run.automation.IntegrationScreenshots;
import lombok.extern.slf4j.Slf4j;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.InactivityFpsLimit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Slf4j
public class IntegrationClientOptions {

    // Lower than a player's usual settings so integration runs render and tick less.
    private static final int INTEGRATION_FRAMERATE_LIMIT = 60;
    // Covers the furthest integration scene (about 60 blocks, under 4 chunks) with margin.
    private static final int INTEGRATION_RENDER_DISTANCE_CHUNKS = 8;
    // Furthest scene entities sit about 32 blocks away, so 5 chunks keeps them ticking.
    private static final int INTEGRATION_SIMULATION_DISTANCE_CHUNKS = 5;

    /**
     * Applies the integration settings.
     *
     * @param minecraft the running client
     */
    public void apply(Minecraft minecraft) {
        installRestoreHook();
        Options options = minecraft.options;
        options.inactivityFpsLimit().set(InactivityFpsLimit.MINIMIZED);
        options.framerateLimit().set(INTEGRATION_FRAMERATE_LIMIT);
        options.renderDistance().set(INTEGRATION_RENDER_DISTANCE_CHUNKS);
        options.simulationDistance().set(INTEGRATION_SIMULATION_DISTANCE_CHUNKS);
        options.pauseOnLostFocus = false;
        // The hidden desktop never focuses the window. Integration runs skip the config save on exit, so this stays in memory.
        AlumiteRuntime.INSTANCE.getSettings().getUnfocusedFpsCap().setValue(false);
        if (IntegrationScreenshots.INSTANCE.isEnabled()) {
            applyStillShotOptions(options);
        }
    }

    /**
     * Hides clouds and splash text and fixes the panorama and enchantment glint at one position for screenshot runs.
     *
     * @param options the client options to change in memory; the player's file is restored at exit
     */
    private void applyStillShotOptions(Options options) {
        options.cloudStatus().set(CloudStatus.OFF);
        options.panoramaSpeed().set(0.0D);
        options.glintSpeed().set(0.0D);
        options.hideSplashTexts().set(true);
    }

    /**
     * Snapshots {@code options.txt} now and writes it back at JVM shutdown, after the game's own final save.
     */
    private void installRestoreHook() {
        Path optionsFile = FabricLoader.getInstance().getGameDir().resolve("options.txt");
        byte[] original;
        try {
            original = Files.exists(optionsFile) ? Files.readAllBytes(optionsFile) : null;
        } catch (IOException exception) {
            log.warn("Integration run could not snapshot options.txt: {}", exception.toString());
            return;
        }
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                if (original == null) {
                    Files.deleteIfExists(optionsFile);
                } else {
                    Files.write(optionsFile, original);
                }
            } catch (IOException exception) {
                System.err.println("Integration run could not restore options.txt: " + exception);
            }
        }, "alumite-integration-options-restore"));
    }
}

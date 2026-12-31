package cc.fascinated.fascinatedutils.debug.perf.run.world;

import cc.fascinated.fascinatedutils.debug.perf.run.automation.PerfScreenshots;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.InactivityFpsLimit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Puts the client in a state where frame times reflect the work done, not a limiter: VSync off, no frame rate cap,
 * no inactivity throttling and no pause when the window loses focus. The player's {@code options.txt} is restored
 * when the JVM exits, so a perf run never changes their settings.
 */
@Slf4j
public class PerfClientOptions {
    private static final int UNLIMITED_FRAMERATE = 260;

    private boolean restoreHookInstalled;

    /**
     * Applies the benchmark settings. Safe to call more than once.
     *
     * @param minecraft the running client
     */
    public void apply(Minecraft minecraft) {
        installRestoreHook();
        Options options = minecraft.options;
        options.enableVsync().set(false);
        options.framerateLimit().set(UNLIMITED_FRAMERATE);
        options.inactivityFpsLimit().set(InactivityFpsLimit.MINIMIZED);
        options.pauseOnLostFocus = false;
        if (PerfScreenshots.INSTANCE.isEnabled()) {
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
        if (restoreHookInstalled) {
            return;
        }
        restoreHookInstalled = true;
        Path optionsFile = FabricLoader.getInstance().getGameDir().resolve("options.txt");
        byte[] original;
        try {
            original = Files.exists(optionsFile) ? Files.readAllBytes(optionsFile) : null;
        } catch (IOException exception) {
            log.warn("Perf run could not snapshot options.txt: {}", exception.toString());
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
                System.err.println("Perf run could not restore options.txt: " + exception);
            }
        }, "alumite-perf-options-restore"));
    }
}

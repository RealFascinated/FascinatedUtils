package cc.fascinated.fascinatedutils.debug;

import cc.fascinated.fascinatedutils.client.runtime.AlumiteRuntime;
import cc.fascinated.fascinatedutils.common.util.ByteUtils;
import cc.fascinated.fascinatedutils.common.timing.ValueSmoother;
import cc.fascinated.fascinatedutils.systems.texture.TextureManager;
import cc.fascinated.fascinatedutils.systems.turboentities.EntitiesCullTask;
import cc.fascinated.fascinatedutils.systems.turboentities.TurboEntities;
import cc.fascinated.fascinatedutils.systems.turboparticles.ParticleCullTask;
import cc.fascinated.fascinatedutils.systems.turboparticles.TurboParticles;
import net.minecraft.client.Minecraft;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Builds the text lines of the Alumite F3 sections. The smoothed values persist across frames so the overlay does not
 * flicker between samples.
 */
public class AlumiteDebugLines {
    private static final String PREFIX = "§7[Alumite]§r ";
    private static final String DISABLED = "§7Disabled";
    private static final String STOPPED = "§cStopped";
    private static final String PAUSED = "§ePaused";
    private static final String NO_WORLD = "§7Not in world";

    private static final Map<String, ValueSmoother> SMOOTHERS = new HashMap<>();

    private static String formatStat(int numerator, int denominator) {
        return numerator + "/" + denominator;
    }

    private static double smooth(String key, double value, double deltaSeconds) {
        return SMOOTHERS.computeIfAbsent(key, ignored -> new ValueSmoother(500)).smooth(value, deltaSeconds);
    }

    private static long smoothCount(String key, double value, double deltaSeconds) {
        return Math.round(smooth(key, value, deltaSeconds));
    }

    private static int smoothInt(String key, int value, double deltaSeconds) {
        return (int) smoothCount(key, value, deltaSeconds);
    }

    private static String smoothStat(String key, int numerator, int denominator, double deltaSeconds) {
        return formatStat(smoothInt(key + ".num", numerator, deltaSeconds), smoothInt(key + ".den", denominator, deltaSeconds));
    }

    private static void resetSmoothers(String prefix) {
        SMOOTHERS.entrySet().removeIf(entry -> entry.getKey().startsWith(prefix));
    }

    /**
     * Builds the F3 lines of the turbo entities section.
     *
     * @param deltaSeconds the elapsed real time in seconds since the last display
     * @return the lines of the section
     */
    public static List<String> turboEntitiesLines(double deltaSeconds) {
        TurboEntities turboEntities = AlumiteRuntime.INSTANCE.getTurboEntities();
        EntitiesCullTask cullTask = turboEntities.getCullTask();
        if (cullTask == null) {
            resetSmoothers("entities.");
            return List.of(PREFIX + "Turbo Entities " + inactiveStatus(AlumiteRuntime.INSTANCE.getSettings().getTurboEntities().isEnabled()));
        }
        int consideredBlockEntities = cullTask.getConsideredBlockEntityCount();
        int visibleBlockEntities = consideredBlockEntities - cullTask.getCulledBlockEntityCount();
        int consideredEntities = cullTask.getConsideredEntityCount();
        int visibleEntities = consideredEntities - cullTask.getCulledEntityCount();
        int consideredFrames = turboEntities.itemFrameCounters.getLastConsidered();
        int consideredSigns = turboEntities.signCounters.getLastConsidered();
        int skipped = turboEntities.getLastSkippedEntityTicks();
        int total = turboEntities.getLastTickedEntities() + skipped;
        double passMs = smooth("entities.pass", cullTask.getLastPassNanos() / 1_000_000.0, deltaSeconds);
        double snapshotMs = smooth("entities.snapshot", turboEntities.getLastSnapshotNanos() / 1_000_000.0, deltaSeconds);
        return List.of(PREFIX + "Turbo Entities E " + smoothStat("entities.e", visibleEntities, consideredEntities, deltaSeconds) + " BE " + smoothStat("entities.be", visibleBlockEntities, consideredBlockEntities, deltaSeconds) + " Frames " + smoothStat("entities.frames", consideredFrames - turboEntities.itemFrameCounters.getLastCulled(), consideredFrames, deltaSeconds) + " Signs " + smoothStat("entities.signs", consideredSigns - turboEntities.signCounters.getLastCulled(), consideredSigns, deltaSeconds),
                String.format(Locale.ENGLISH, PREFIX + "Turbo Entities Tick %s Pass %.2f ms Snapshot %.2f ms %s", smoothStat("entities.tick", total - skipped, total, deltaSeconds), passMs, snapshotMs, threadStatus(turboEntities.isCullThreadAlive())));
    }

    private static String threadStatus(boolean alive) {
        if (Minecraft.getInstance().isPaused()) {
            return PAUSED;
        }
        return alive ? "" : STOPPED;
    }

    private static String inactiveStatus(boolean settingEnabled) {
        return settingEnabled ? NO_WORLD : DISABLED;
    }

    /**
     * Builds the F3 lines of the turbo particles section.
     *
     * @param deltaSeconds the elapsed real time in seconds since the last display
     * @return the lines of the section
     */
    public static List<String> turboParticlesLines(double deltaSeconds) {
        TurboParticles particles = AlumiteRuntime.INSTANCE.getTurboParticles();
        ParticleCullTask particleCullTask = particles.getCullTask();
        if (particleCullTask == null) {
            resetSmoothers("particles.");
            return List.of(PREFIX + "Turbo Particles " + inactiveStatus(AlumiteRuntime.INSTANCE.getSettings().getTurboParticles().isEnabled()));
        }
        int consideredParticles = particleCullTask.getConsideredParticleCount();
        int visibleParticles = consideredParticles - particleCullTask.getCulledParticleCount();
        double passMs = smooth("particles.pass", particleCullTask.getLastPassNanos() / 1_000_000.0, deltaSeconds);
        double tickMs = smooth("particles.tick", particles.getAsyncTicker().getLastTickNanos() / 1_000_000.0, deltaSeconds);
        return List.of(String.format(Locale.ENGLISH, PREFIX + "Turbo Particles %s Pass %.2f ms Tick %.2f ms %s", smoothStat("particles.count", visibleParticles, consideredParticles, deltaSeconds), passMs, tickMs, threadStatus(particles.isCullThreadAlive())));
    }

    /**
     * Builds the F3 line of the texture cache section.
     *
     * @param textureManager the texture manager whose cache is reported
     * @param deltaSeconds the elapsed real time in seconds since the last display
     * @return the lines of the section
     */
    public static List<String> textureLines(TextureManager textureManager, double deltaSeconds) {
        long textureCount = smoothCount("textures.count", textureManager.loadedTextures(), deltaSeconds);
        long textureBytes = smoothCount("textures.bytes", textureManager.loadedTextureTotalSize(), deltaSeconds);
        return List.of(PREFIX + "Cached Textures " + textureCount + " (" + ByteUtils.formatBytes(textureBytes, 2) + ")");
    }
}

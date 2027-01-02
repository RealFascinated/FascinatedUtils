package cc.fascinated.fascinatedutils.debug;

import cc.fascinated.fascinatedutils.client.runtime.AlumiteRuntime;
import cc.fascinated.fascinatedutils.common.util.ByteUtils;
import cc.fascinated.fascinatedutils.common.timing.ValueSmoother;
import cc.fascinated.fascinatedutils.systems.chat.translate.ChatTranslator;
import cc.fascinated.fascinatedutils.systems.chat.translate.TranslationCache;
import cc.fascinated.fascinatedutils.systems.chat.translate.TranslationStatistics;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.translation.TranslationModule;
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
import java.util.Optional;

/**
 * Builds the text lines of the Alumite F3 sections. The smoothed values persist across frames so the overlay does not
 * flicker between samples.
 */
public class AlumiteDebugLines {
    /**
     * The Alumite tag prepended to each F3 line of a version whose group header does not already name Alumite.
     */
    public static final String LINE_PREFIX = "§7[Alumite]§r ";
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
     * @param linePrefix the tag prepended to each line, empty when the F3 group header already names Alumite
     * @param deltaSeconds the elapsed real time in seconds since the last display
     * @return the lines of the section
     */
    public static List<String> turboEntitiesLines(String linePrefix, double deltaSeconds) {
        TurboEntities turboEntities = AlumiteRuntime.INSTANCE.getTurboEntities();
        EntitiesCullTask cullTask = turboEntities.getCullTask();
        if (cullTask == null) {
            resetSmoothers("entities.");
            return List.of(linePrefix + "Turbo Entities " + inactiveStatus(AlumiteRuntime.INSTANCE.getSettings().getTurboEntities().isEnabled()));
        }
        int consideredBlockEntities = cullTask.getConsideredBlockEntityCount();
        int drawnBlockEntities = turboEntities.getBlockEntityCounter().getDrawnCount();
        int consideredEntities = cullTask.getConsideredEntityCount();
        int drawnEntities = turboEntities.getEntityCounter().getDrawnCount();
        int consideredSigns = turboEntities.signCounters.getLastConsidered();
        double passMs = smooth("entities.pass", cullTask.getLastPassNanos() / 1_000_000.0, deltaSeconds);
        double snapshotMs = smooth("entities.snapshot", turboEntities.getLastSnapshotNanos() / 1_000_000.0, deltaSeconds);
        return List.of(linePrefix + "Turbo Entities E " + smoothStat("entities.e", drawnEntities, consideredEntities, deltaSeconds) + " BE " + smoothStat("entities.be", drawnBlockEntities, consideredBlockEntities, deltaSeconds) + " Signs " + smoothStat("entities.signs", consideredSigns - turboEntities.signCounters.getLastCulled(), consideredSigns, deltaSeconds),
                String.format(Locale.ENGLISH, linePrefix + "Turbo Entities Pass %.2f ms Snapshot %.2f ms %s", passMs, snapshotMs, threadStatus(turboEntities.isCullThreadAlive())));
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
     * @param linePrefix the tag prepended to each line, empty when the F3 group header already names Alumite
     * @param deltaSeconds the elapsed real time in seconds since the last display
     * @return the lines of the section
     */
    public static List<String> turboParticlesLines(String linePrefix, double deltaSeconds) {
        TurboParticles particles = AlumiteRuntime.INSTANCE.getTurboParticles();
        ParticleCullTask particleCullTask = particles.getCullTask();
        if (particleCullTask == null) {
            resetSmoothers("particles.");
            return List.of(linePrefix + "Turbo Particles " + inactiveStatus(AlumiteRuntime.INSTANCE.getSettings().getTurboParticles().isEnabled()));
        }
        int consideredParticles = particleCullTask.getConsideredParticleCount();
        int drawnParticles = particles.getParticleCounter().getDrawnCount();
        double passMs = smooth("particles.pass", particleCullTask.getLastPassNanos() / 1_000_000.0, deltaSeconds);
        double tickMs = smooth("particles.tick", particles.getAsyncTicker().getLastTickNanos() / 1_000_000.0, deltaSeconds);
        return List.of(String.format(Locale.ENGLISH, linePrefix + "Turbo Particles %s Pass %.2f ms Tick %.2f ms %s", smoothStat("particles.count", drawnParticles, consideredParticles, deltaSeconds), passMs, tickMs, threadStatus(particles.isCullThreadAlive())));
    }

    /**
     * Builds the F3 line of the texture cache section.
     *
     * @param linePrefix the tag prepended to each line, empty when the F3 group header already names Alumite
     * @param textureManager the texture manager whose cache is reported
     * @param deltaSeconds the elapsed real time in seconds since the last display
     * @return the lines of the section
     */
    public static List<String> textureLines(String linePrefix, TextureManager textureManager, double deltaSeconds) {
        long textureCount = smoothCount("textures.count", textureManager.loadedTextures(), deltaSeconds);
        long textureBytes = smoothCount("textures.bytes", textureManager.loadedTextureTotalSize(), deltaSeconds);
        return List.of(linePrefix + "Cached Textures " + textureCount + " (" + ByteUtils.formatBytes(textureBytes, 2) + ")");
    }

    /**
     * Builds the F3 line of the chat translation section with this session's request counts and the result cache. The
     * section is empty while the Translation module is disabled.
     *
     * @param linePrefix the tag prepended to the line, empty when the F3 group header already names Alumite
     * @return the lines of the section, empty while the Translation module is disabled
     */
    public static List<String> translationLines(String linePrefix) {
        Optional<TranslationModule> translationModule = ModuleRegistry.INSTANCE.getModule(TranslationModule.class);
        if (translationModule.isEmpty() || !translationModule.get().isEnabled()) {
            return List.of();
        }
        ChatTranslator chatTranslator = translationModule.get().getChatTranslator();
        TranslationStatistics statistics = chatTranslator.getStatistics();
        TranslationCache translationCache = chatTranslator.getTranslationCache();
        String line = linePrefix + "Translate: " + statistics.getSentCount() + " sent, " + statistics.getSkippedCount() + " skipped, "
                + statistics.getCachedHitCount() + " cached hits, cache " + translationCache.size() + " (" + ByteUtils.formatBytes(translationCache.estimatedBytes(), 1) + " / "
                + ByteUtils.formatBytes(TranslationCache.CAPACITY_BYTES, 1) + ")";
        if (statistics.getFailedCount() > 0) {
            line += ", " + statistics.getFailedCount() + " failed";
        }
        return List.of(line);
    }
}

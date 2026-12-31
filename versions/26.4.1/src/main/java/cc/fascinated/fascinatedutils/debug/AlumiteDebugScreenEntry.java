package cc.fascinated.fascinatedutils.debug;

import cc.fascinated.fascinatedutils.client.runtime.AlumiteRuntime;
import cc.fascinated.fascinatedutils.common.util.ByteUtils;
import cc.fascinated.fascinatedutils.common.timing.ValueSmoother;
import cc.fascinated.fascinatedutils.systems.texture.TextureManager;
import cc.fascinated.fascinatedutils.systems.turboentities.BlockModelCache;
import cc.fascinated.fascinatedutils.systems.turboentities.EntitiesCullTask;
import cc.fascinated.fascinatedutils.systems.turboentities.TurboEntities;
import cc.fascinated.fascinatedutils.systems.turboparticles.ParticleCullTask;
import cc.fascinated.fascinatedutils.systems.turboparticles.TurboParticles;
import cc.fascinated.fascinatedutils.systems.turboweather.TurboWeather;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.gui.components.debug.DebugEntryCategory;
import net.minecraft.client.gui.components.debug.DebugGroup;
import net.minecraft.client.gui.components.debug.DebugScreenDisplayer;
import net.minecraft.client.gui.components.debug.DebugScreenEntry;
import net.minecraft.client.gui.components.debug.DebugScreenEntryStatus;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Locale;
import java.util.function.DoubleFunction;

@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class AlumiteDebugScreenEntry implements DebugScreenEntry {
    private static final DebugEntryCategory CATEGORY = new DebugEntryCategory(Component.literal("Alumite"), 3.0F);
    private static final DebugGroup GROUP = new DebugGroup(Component.literal("Alumite"), OptionalInt.empty(), Optional.empty()) {};
    /** Key of the HUD entry, whose status tells the HUD profiler whether the F3 overlay shows it. */
    public static final ResourceKey<DebugScreenEntry> HUD_ENTRY_KEY = entryKey("alumite_hud");
    private static final String PREFIX = "§7[Alumite]§r ";
    private static final String DISABLED = "§7Disabled";
    private static final String STOPPED = "§cStopped";
    private static final String PAUSED = "§ePaused";
    private static final String NO_WORLD = "§7Not in world";

    private static final Map<String, ValueSmoother> SMOOTHERS = new HashMap<>();

    private final DoubleFunction<List<String>> lineBuilder;
    private long lastDisplayNanos = System.nanoTime();

    /**
     * Registers every Alumite section with vanilla so each shows as its own toggle in the F3 overlay and the debug options screen.
     *
     * @param textureManager the texture manager whose cache the texture section reports
     */
    public static void register(TextureManager textureManager) {
        registerEntry("alumite_hud", AlumiteDebugScreenEntry::hudLines);
        registerEntry("alumite_turbo_entities", AlumiteDebugScreenEntry::turboEntitiesLines);
        registerEntry("alumite_turbo_particles", AlumiteDebugScreenEntry::turboParticlesLines);
        registerEntry("alumite_turbo_weather", AlumiteDebugScreenEntry::turboWeatherLines);
        registerEntry("alumite_textures", deltaSeconds -> textureLines(textureManager, deltaSeconds));
    }

    /**
     * Builds the registry key of an Alumite F3 entry.
     *
     * @param path the entry's path inside the alumite namespace
     * @return the key the entry is registered under
     */
    private static ResourceKey<DebugScreenEntry> entryKey(String path) {
        return ResourceKey.create(ClientRegistries.DEBUG_SCREEN_ENTRY, Identifier.fromNamespaceAndPath("alumite", path));
    }

    /**
     * Whether the F3 overlay shows the Alumite HUD entry, which is what turns the HUD frame profiler on.
     *
     * @return true when the HUD entry is not hidden
     */
    public static boolean isHudEntryShown() {
        return Minecraft.getInstance().debugEntries.getStatus(HUD_ENTRY_KEY) != DebugScreenEntryStatus.NEVER;
    }

    private static void registerEntry(String path, DoubleFunction<List<String>> lineBuilder) {
        Registry.register(BuiltInClientRegistries.DEBUG_SCREEN_ENTRY, entryKey(path), new AlumiteDebugScreenEntry(lineBuilder));
    }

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

    private static List<String> hudLines(double deltaSeconds) {
        HudFrameProfiler profiler = HudFrameProfiler.INSTANCE;
        double cpuMs = smooth("hud.cpu", (profiler.getLastBuildNanos() + profiler.getLastGuiPassNanos()) / 1_000_000.0, deltaSeconds);
        String gpu = "n/a";
        if (profiler.isGpuSupported() && profiler.getLastGpuNanos() >= 0L) {
            gpu = String.format(Locale.ENGLISH, "%.2f ms", smooth("hud.gpu", profiler.getLastGpuNanos() / 1_000_000.0, deltaSeconds));
        }
        // The HUD is hidden while the overlay is open, so its figures are the last ones measured before it opened.
        String stale = Minecraft.getInstance().debugEntries.isOverlayVisible() ? " (last)" : "";
        return List.of(String.format(Locale.ENGLISH, PREFIX + "HUD %.2f ms cpu · %s gpu%s", cpuMs, gpu, stale));
    }

    private static List<String> turboEntitiesLines(double deltaSeconds) {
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
                String.format(Locale.ENGLISH, PREFIX + "Turbo Entities Tick %s Models %d Pass %.2f ms Snapshot %.2f ms %s", smoothStat("entities.tick", total - skipped, total, deltaSeconds), smoothCount("entities.models", BlockModelCache.INSTANCE.size(), deltaSeconds), passMs, snapshotMs, threadStatus(turboEntities.isCullThreadAlive())));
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

    private static List<String> turboParticlesLines(double deltaSeconds) {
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

    private static List<String> turboWeatherLines(double deltaSeconds) {
        TurboWeather weather = AlumiteRuntime.INSTANCE.getTurboWeather();
        if (!weather.isEnabled()) {
            resetSmoothers("weather.");
            return List.of(PREFIX + "Turbo Weather " + inactiveStatus(AlumiteRuntime.INSTANCE.getSettings().getTurboWeather().isEnabled()));
        }
        TurboWeather.ColumnTable heights = weather.heights();
        TurboWeather.ColumnTable precipitations = weather.precipitations();
        TurboWeather.ColumnTable lights = weather.lights();
        return List.of(PREFIX + "Turbo Weather Height " + smoothStat("weather.height", heights.getLastHits(), heights.getLastLookups(), deltaSeconds) + " Precip " + smoothStat("weather.precip", precipitations.getLastHits(), precipitations.getLastLookups(), deltaSeconds) + " Light " + smoothStat("weather.light", lights.getLastHits(), lights.getLastLookups(), deltaSeconds));
    }

    private static List<String> textureLines(TextureManager textureManager, double deltaSeconds) {
        long textureCount = smoothCount("textures.count", textureManager.loadedTextures(), deltaSeconds);
        long textureBytes = smoothCount("textures.bytes", textureManager.loadedTextureTotalSize(), deltaSeconds);
        return List.of(PREFIX + "Cached Textures " + textureCount + " (" + ByteUtils.formatBytes(textureBytes, 2) + ")");
    }

    @Override
    public void display(DebugScreenDisplayer displayer, @Nullable Level serverOrClientLevel, @Nullable LevelChunk clientChunk, @Nullable LevelChunk serverChunk) {
        long nowNanos = System.nanoTime();
        double deltaSeconds = (nowNanos - lastDisplayNanos) / 1_000_000_000.0;
        lastDisplayNanos = nowNanos;
        displayer.addToGroup(GROUP,lineBuilder.apply(deltaSeconds));
    }

    @Override
    public DebugEntryCategory category() {
        return CATEGORY;
    }
}

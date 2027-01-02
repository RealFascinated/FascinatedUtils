package cc.fascinated.fascinatedutils.debug;

import cc.fascinated.fascinatedutils.systems.texture.TextureManager;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import net.minecraft.client.gui.components.debug.DebugEntryCategory;
import net.minecraft.client.gui.components.debug.DebugScreenDisplayer;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.gui.components.debug.DebugGroup;
import net.minecraft.client.gui.components.debug.DebugScreenEntry;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.DoubleFunction;

@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class AlumiteDebugScreenEntry implements DebugScreenEntry {
    private static final DebugEntryCategory CATEGORY = new DebugEntryCategory(Component.literal("Alumite"), 3.0F);
    private static final DebugGroup GROUP = new DebugGroup(Component.literal("Alumite"), OptionalInt.empty(), Optional.empty()) {};

    private final DoubleFunction<List<String>> lineBuilder;
    private long lastDisplayNanos = System.nanoTime();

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
     * Registers every Alumite section with vanilla so each shows as its own toggle in the F3 overlay and the debug options screen.
     *
     * @param textureManager the texture manager whose cache the texture section reports
     */
    public static void register(TextureManager textureManager) {
        registerEntry("alumite_turbo_entities", deltaSeconds -> AlumiteDebugLines.turboEntitiesLines("", deltaSeconds));
        registerEntry("alumite_turbo_particles", deltaSeconds -> AlumiteDebugLines.turboParticlesLines("", deltaSeconds));
        registerEntry("alumite_textures", deltaSeconds -> AlumiteDebugLines.textureLines("", textureManager, deltaSeconds));
        registerEntry("alumite_translation", ignoredDeltaSeconds -> AlumiteDebugLines.translationLines(""));
    }

    private static void registerEntry(String path, DoubleFunction<List<String>> lineBuilder) {
        Registry.register(BuiltInClientRegistries.DEBUG_SCREEN_ENTRY, entryKey(path), new AlumiteDebugScreenEntry(lineBuilder));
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

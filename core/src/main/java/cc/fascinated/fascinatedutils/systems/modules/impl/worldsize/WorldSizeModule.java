package cc.fascinated.fascinatedutils.systems.modules.impl.worldsize;

import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.common.util.ByteUtils;
import cc.fascinated.fascinatedutils.systems.modules.Module;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleCategory;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleId;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleRestriction;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import cc.fascinated.fascinatedutils.platform.client.view.ClientView;

public class WorldSizeModule extends Module {

    private volatile Map<String, String> worldSizes = Map.of();
    private final Path savesDirectory;

    /**
     * Creates the world size module.
     *
     * @param translator the active translations
     * @param clientView reports the session type so sizes are only shown for singleplayer worlds
     * @param savesDirectory the folder that holds one directory per world
     */
    public WorldSizeModule(Translator translator, ClientView clientView, Path savesDirectory) {
        super(translator, ModuleId.WORLD_SIZE, ModUiTextures.WORLD, ModuleCategory.GENERAL, true);
        this.savesDirectory = savesDirectory;
        addRestriction(ModuleRestriction.singleplayerOnly(clientView));
    }

    /**
     * Returns the cached formatted size for the given level ID, if available.
     *
     * @param levelId the save folder name
     * @return the formatted size string, or empty if not yet computed
     */
    public Optional<String> getFormattedSize(String levelId) {
        return Optional.ofNullable(worldSizes.get(levelId));
    }

    /**
     * Triggers an asynchronous refresh of all world sizes from the saves directory.
     * Does nothing if the module is disabled.
     */
    public void refreshSizes() {
        if (!isEnabled()) {
            return;
        }
        Thread.ofVirtual().start(() -> {
            Map<String, String> newSizes = new HashMap<>();
            try (Stream<Path> dirs = Files.list(savesDirectory)) {
                dirs.filter(Files::isDirectory).forEach(dir -> {
                    String levelId = dir.getFileName().toString();
                    try {
                        long bytes = computeSize(dir);
                        newSizes.put(levelId, ByteUtils.formatBytes(bytes, 1));
                    } catch (IOException | UncheckedIOException ignored) {
                        // A file vanished mid-walk (e.g. an autosave); skip this world's size.
                    }
                });
            } catch (IOException | UncheckedIOException ignored) {
            }
            // Publish a complete map in one step so readers never see a half-filled or empty one.
            worldSizes = Map.copyOf(newSizes);
        });
    }

    private long computeSize(Path dir) throws IOException {
        try (Stream<Path> stream = Files.walk(dir)) {
            return stream.filter(Files::isRegularFile).mapToLong(path -> path.toFile().length()).sum();
        }
    }
}

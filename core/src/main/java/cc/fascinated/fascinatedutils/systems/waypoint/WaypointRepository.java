package cc.fascinated.fascinatedutils.systems.waypoint;

import cc.fascinated.fascinatedutils.Constants;
import cc.fascinated.fascinatedutils.common.color.SettingColor;
import cc.fascinated.fascinatedutils.platform.client.view.ClientView;
import cc.fascinated.fascinatedutils.platform.client.session.WorldIdentity;
import cc.fascinated.fascinatedutils.systems.config.io.AtomicFiles;
import cc.fascinated.fascinatedutils.systems.config.io.JsonOverlay;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

@Slf4j
public class WaypointRepository {
    private final ClientView clientView;
    private final WorldIdentity worldIdentity;

    private List<Waypoint> waypoints = new ArrayList<>();
    private List<JsonElement> unparsedEntries = new ArrayList<>();
    /**
     * The stored object of every loaded waypoint, so fields this build does not know are written back on save.
     */
    private Map<UUID, JsonObject> storedEntries = new HashMap<>();
    private Path waypointsFile;
    private boolean saveBlocked;
    private List<Waypoint> currentWorldWaypoints;
    private int cachedSessionGeneration;
    private String migratedWorldKey;

    /**
     * Creates the repository and loads the waypoints file before any waypoint is read.
     *
     * @param file the waypoints file to read and save to
     * @param clientView reports whether the client is in singleplayer
     * @param worldIdentity identifies the world the waypoints belong to
     */
    public WaypointRepository(Path file, ClientView clientView, WorldIdentity worldIdentity) {
        this.clientView = clientView;
        this.worldIdentity = worldIdentity;
        waypointsFile = file;
        loadWaypoints();
    }

    private void loadWaypoints() {
        currentWorldWaypoints = null;
        storedEntries = new HashMap<>();
        if (!Files.isRegularFile(waypointsFile)) {
            waypoints = new ArrayList<>();
            return;
        }
        List<Waypoint> loaded = new ArrayList<>();
        List<JsonElement> unparsed = new ArrayList<>();
        try {
            String json = Files.readString(waypointsFile, StandardCharsets.UTF_8);
            JsonElement element = Constants.GSON.fromJson(json, JsonElement.class);
            if (element != null && !element.isJsonArray()) {
                throw new JsonParseException("waypoints file is not a JSON array");
            }
            if (element != null) {
                for (JsonElement entry : element.getAsJsonArray()) {
                    try {
                        Waypoint waypoint = Waypoint.defaults().deserialize(entry, Constants.GSON);
                        loaded.add(waypoint);
                        storedEntries.put(waypoint.getId(), entry.getAsJsonObject());
                    } catch (Exception exception) {
                        // Keep the raw entry so it is written back instead of being silently erased on the next save.
                        unparsed.add(entry);
                        log.warn("Failed to load waypoint: {}", exception.toString());
                    }
                }
            }
        } catch (IOException exception) {
            // Do not overwrite a file we could not read with only the waypoints created this session.
            saveBlocked = true;
            log.warn("Failed to read waypoints file, saving is disabled this session: {}", exception.toString());
        } catch (JsonParseException exception) {
            quarantineCorruptFile(exception);
        }
        waypoints = loaded;
        unparsedEntries = unparsed;
    }

    private void quarantineCorruptFile(Exception error) {
        try {
            Path corruptPath = AtomicFiles.INSTANCE.quarantine(waypointsFile, false);
            log.warn("Waypoints file is corrupt ({}); moved to {}", error.toString(), corruptPath);
        } catch (IOException moveError) {
            saveBlocked = true;
            log.warn("Waypoints file is corrupt ({}) and could not be moved aside, saving is disabled this session: {}", error.toString(), moveError.toString());
        }
    }

    /**
     * Returns all waypoints matching the current world key.
     * For multiplayer, pass the server IP; for singleplayer, pass the level name.
     *
     * @return matching waypoints
     */
    public List<Waypoint> getForCurrentWorldKey() {
        int sessionGeneration = worldIdentity.sessionGeneration();
        if (currentWorldWaypoints == null || sessionGeneration != cachedSessionGeneration) {
            rebuildCurrentWorldWaypoints(sessionGeneration);
        }
        return currentWorldWaypoints;
    }

    /**
     * Rebuilds the cached waypoints for the current world, running the legacy migration first.
     * Called when the session generation changes.
     *
     * @param sessionGeneration the session generation the cache is built for
     */
    private void rebuildCurrentWorldWaypoints(int sessionGeneration) {
        String worldKey = getWorldKey();
        migrateLegacySingleplayerKey(worldKey);
        cachedSessionGeneration = sessionGeneration;
        currentWorldWaypoints = waypoints.stream().filter(waypoint -> waypoint.getWorldKey().equals(worldKey)).toList();
    }

    /**
     * Moves waypoints stored under the old display-name based singleplayer key to the save-folder based key,
     * but only when nothing is stored under the new key yet. Runs once per world key.
     *
     * @param worldKey the current world key
     */
    private void migrateLegacySingleplayerKey(String worldKey) {
        if (worldKey.equals(migratedWorldKey)) {
            return;
        }
        migratedWorldKey = worldKey;
        if (!clientView.isSingleplayer() || waypoints.stream().anyMatch(waypoint -> waypoint.getWorldKey().equals(worldKey))) {
            return;
        }
        String legacyKey = worldIdentity.legacySingleplayerKey();
        if (legacyKey.equals(worldKey)) {
            return;
        }
        boolean migrated = false;
        for (Waypoint waypoint : waypoints) {
            if (waypoint.getWorldKey().equals(legacyKey)) {
                waypoint.setWorldKey(worldKey);
                migrated = true;
            }
        }
        if (migrated) {
            save();
        }
    }

    /**
     * Returns all waypoints across all servers.
     *
     * @return unmodifiable view of the full waypoint list
     */
    public List<Waypoint> list() {
        return Collections.unmodifiableList(waypoints);
    }

    public String getWorldKey() {
        return worldIdentity.worldKey();
    }

    /**
     * Creates a new waypoint, adds it to the cache, and persists it.
     *
     * @param name      display name
     * @param type      waypoint type
     * @param x         world X coordinate
     * @param y         world Y coordinate
     * @param z         world Z coordinate
     * @param dimension dimension resource location (e.g. "minecraft:overworld")
     * @param color     ARGB color
     * @return the newly created waypoint
     */
    public Waypoint create(String name, WaypointType type, double x, double y, double z, String dimension, SettingColor color) {
        Waypoint waypoint = Waypoint.create(UUID.randomUUID(), type, name, getWorldKey(), x, y, z, dimension, true, true, true, color.copy());
        waypoints.add(waypoint);
        save();
        return waypoint;
    }

    /**
     * Deletes the waypoint with the given ID and persists the change.
     *
     * @param id the waypoint UUID
     * @return true if a waypoint was removed, false if not found
     */
    public boolean delete(UUID id) {
        List<Waypoint> updated = waypoints.stream().filter(waypoint -> !waypoint.getId().equals(id)).toList();
        if (updated.size() == waypoints.size()) {
            return false;
        }
        waypoints = new ArrayList<>(updated);
        save();
        return true;
    }

    /**
     * Persists all cached waypoints to disk. Fields of a waypoint that this build does not know are kept.
     */
    public void save() {
        currentWorldWaypoints = null;
        if (saveBlocked) {
            return;
        }
        JsonArray array = new JsonArray();
        Map<UUID, JsonObject> savedEntries = new HashMap<>();
        for (Waypoint waypoint : waypoints) {
            JsonObject known = waypoint.serialize(Constants.GSON).getAsJsonObject();
            JsonObject merged = JsonOverlay.INSTANCE.overlay(storedEntries.getOrDefault(waypoint.getId(), new JsonObject()), known);
            savedEntries.put(waypoint.getId(), merged);
            array.add(merged);
        }
        for (JsonElement unparsedEntry : unparsedEntries) {
            array.add(unparsedEntry);
        }
        try {
            AtomicFiles.INSTANCE.writeAtomically(waypointsFile, Constants.GSON.toJson(array));
            storedEntries = savedEntries;
        } catch (IOException exception) {
            log.warn("Failed to save waypoints: {}", exception.toString());
        }
    }
}


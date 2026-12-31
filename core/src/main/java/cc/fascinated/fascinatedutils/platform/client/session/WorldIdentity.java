package cc.fascinated.fascinatedutils.platform.client.session;

/**
 * Identifies the active world or server for waypoint storage.
 */
public interface WorldIdentity {
    /**
     * Reads the persisted storage key for the current world or server.
     *
     * @return the waypoint storage key
     */
    String worldKey();

    /**
     * Reads a counter that changes whenever the loaded level, server data or connection is replaced. Callers compare it
     * for equality only, so a per-frame read stays allocation free.
     *
     * @return the current generation
     */
    int sessionGeneration();

    /**
     * Reads the key that waypoints used before singleplayer worlds were keyed by save folder, so they can be migrated.
     *
     * @return the legacy key, or an empty string when no singleplayer world is loaded
     */
    String legacySingleplayerKey();
}

package cc.fascinated.fascinatedutils.platform.client;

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
}

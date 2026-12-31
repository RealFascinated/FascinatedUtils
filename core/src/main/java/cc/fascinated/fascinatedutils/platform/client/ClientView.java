package cc.fascinated.fascinatedutils.platform.client;

/**
 * Reads client, world and connection state.
 */
public interface ClientView {
    /**
     * Checks whether a world is loaded.
     *
     * @return whether the client is in a world
     */
    boolean inWorld();

    /**
     * Checks for an integrated server.
     *
     * @return whether the current session is singleplayer
     */
    boolean isSingleplayer();

    /**
     * Checks the client pause state.
     *
     * @return whether the game is paused
     */
    boolean isPaused();

    /**
     * Reads the current multiplayer server address.
     *
     * @return the current address, or an empty string when unavailable
     */
    String serverAddress();

    /**
     * Reads the current connection latency.
     *
     * @return the latest latency in milliseconds, or zero when unavailable
     */
    int pingMillis();
}

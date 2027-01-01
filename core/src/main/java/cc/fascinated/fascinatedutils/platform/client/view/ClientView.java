package cc.fascinated.fascinatedutils.platform.client.view;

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
     * Checks whether a vanilla screen, such as a menu or the chat, is open over the game.
     *
     * @return whether any screen is open
     */
    boolean screenOpen();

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

    /**
     * Reads the server brand the connection reported when it joined, such as {@code Hypixel BungeeCord}.
     *
     * @return the brand, or an empty string when there is no player or the server sent none
     */
    String serverBrand();

    /**
     * Reads a counter that changes whenever the client joins a different connection. It is zero while disconnected.
     * Callers compare it for equality only, to act once per connection.
     *
     * @return the current connection generation
     */
    int connectionGeneration();
}

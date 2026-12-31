package cc.fascinated.fascinatedutils.platform.client;

/**
 * Sends messages and commands through the local player.
 */
public interface PlayerActions {
    /**
     * Sends a command to the server.
     *
     * @param command the command without its leading slash
     */
    void sendCommand(String command);

    /**
     * Sends a normal chat message.
     *
     * @param message the chat text to send
     */
    void sendChat(String message);
}

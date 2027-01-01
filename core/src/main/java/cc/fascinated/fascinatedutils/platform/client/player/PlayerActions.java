package cc.fascinated.fascinatedutils.platform.client.player;

/**
 * Sends messages and commands through the local player, and reads or writes the sprint and sneak toggle options.
 */
public interface PlayerActions {
    /**
     * Checks whether sprint is toggled on by the sprint key instead of held down.
     *
     * @return whether the sprint toggle option is enabled
     */
    boolean toggleSprint();

    /**
     * Sets whether sprint is toggled on by the sprint key, and saves the option.
     *
     * @param enabled whether the sprint toggle option is enabled
     */
    void setToggleSprint(boolean enabled);

    /**
     * Checks whether sneak is toggled on by the sneak key instead of held down.
     *
     * @return whether the sneak toggle option is enabled
     */
    boolean toggleSneak();

    /**
     * Sets whether sneak is toggled on by the sneak key, and saves the option.
     *
     * @param enabled whether the sneak toggle option is enabled
     */
    void setToggleSneak(boolean enabled);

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

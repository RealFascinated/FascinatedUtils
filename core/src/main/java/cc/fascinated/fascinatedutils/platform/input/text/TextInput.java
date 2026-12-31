package cc.fascinated.fascinatedutils.platform.input.text;

/**
 * Provides text editing services to a focused input.
 */
public interface TextInput {
    /**
     * Reads the clipboard service used by text editors.
     *
     * @return the platform clipboard
     */
    Clipboard clipboard();

    /**
     * Checks whether the platform's text-editing shortcut modifier is held.
     *
     * @param modifiers the platform-independent modifier bits
     * @return whether a text-editing shortcut can be used
     */
    boolean isShortcutDown(int modifiers);

    /**
     * Starts or stops native text input for a focus owner.
     *
     * @param owner the node that owns text input
     * @param active whether to activate text input for that node
     */
    void setTextInputActive(Object owner, boolean active);
}

package cc.fascinated.fascinatedutils.platform.input.text;

/**
 * Reads and writes text on the system clipboard.
 */
public interface Clipboard {
    /**
     * Reads clipboard text.
     *
     * @return the text on the clipboard
     */
    String read();

    /**
     * Replaces clipboard text.
     *
     * @param text the text to place on the clipboard
     */
    void write(String text);
}

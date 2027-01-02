package cc.fascinated.fascinatedutils.platform.client.chat;

import cc.fascinated.fascinatedutils.platform.gui.text.TextLine;

import java.util.Optional;

/**
 * Edits the visible chat log: stacking duplicates, restoring saved history and marking the session boundary. The
 * game's chat component is never exposed.
 */
public interface ChatLog {

    /**
     * Removes the newest stored message and its wrapped lines from view, without re-wrapping older messages.
     */
    void removeNewest();

    /**
     * Checks whether the newest stored message is the given line, so a stacked duplicate only replaces a line that is
     * still on screen.
     *
     * @param line the line that was shown last
     * @return whether the newest stored message is that line
     */
    boolean newestIs(TextLine line);

    /**
     * Swaps a message that is still stored for its replacement, keeping its position even when newer messages arrived.
     * Nothing changes when the message was already removed or cleared.
     *
     * @param line        the line that is currently shown
     * @param replacement the line to show in its place
     * @return whether the line was found and replaced
     */
    boolean replaceLine(TextLine line, TextLine replacement);

    /**
     * Adds a line without running the chat module transforms or recording it, used when restoring saved history.
     *
     * @param line the saved line to show
     */
    void addDirect(TextLine line);

    /**
     * Adds the divider shown before messages restored from an earlier session.
     */
    void addSessionMarker();

    /**
     * Serializes a line to the JSON text kept in saved chat history.
     *
     * @param line the line to serialize
     * @return the JSON text, or empty when the line cannot be serialized
     */
    Optional<String> encode(TextLine line);

    /**
     * Parses a line from the JSON text kept in saved chat history.
     *
     * @param json the JSON text written by {@link #encode}
     * @return the parsed line, or empty when the text is not a valid line
     */
    Optional<TextLine> decode(String json);
}

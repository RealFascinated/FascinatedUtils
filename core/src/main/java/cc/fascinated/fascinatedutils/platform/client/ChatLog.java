package cc.fascinated.fascinatedutils.platform.client;

import cc.fascinated.fascinatedutils.platform.gui.TextLine;

/**
 * Edits the visible chat log: stacking duplicates, restoring saved history and marking the session boundary. The
 * game's chat component is never exposed.
 */
public interface ChatLog {

    /**
     * Re-wraps the visible chat lines after the stored messages change.
     */
    void refresh();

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
     * Adds a line without running the chat module transforms or recording it, used when restoring saved history.
     *
     * @param line the saved line to show
     */
    void addDirect(TextLine line);

    /**
     * Adds the divider shown before messages restored from an earlier session.
     */
    void addSessionMarker();
}

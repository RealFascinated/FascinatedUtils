package cc.fascinated.fascinatedutils.platform.client.chat;

import cc.fascinated.fascinatedutils.platform.gui.text.TextLine;

/**
 * Restyles game-authored chat while preserving native text styling.
 */
public interface ChatDecorator {
    /**
     * Adds the requested chat decorations.
     *
     * @param message the game-authored message
     * @param timestamp the formatted time, or an empty string to omit it
     * @param duplicateCount the count including this message, with a single message left unmarked
     * @param mention the name to highlight, or an empty string to leave mentions unchanged
     * @param mentionColor the ARGB color for highlighted mentions
     * @return the decorated message
     */
    TextLine decorate(TextLine message, String timestamp, int duplicateCount, String mention, int mentionColor);
}

package cc.fascinated.fascinatedutils.systems.chat.translate;

/**
 * How a translation request is ordered in the request queue. Live requests are sent before backfill requests, so chat that
 * arrives now is not held up by chat that was shown before translation was turned on.
 */
public enum TranslationPriority {
    /**
     * A message that just arrived, or a text surface that is on screen.
     */
    LIVE,
    /**
     * A message that was shown before translation was turned on.
     */
    BACKFILL
}

package cc.fascinated.fascinatedutils.systems.chat;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Pins where the sender prefix of a chat line ends for each server chat format, so only the message text is translated.
 */
class SenderPrefixTest {

    /**
     * Angle-bracket names keep their prefix, including the space after the closing bracket.
     */
    @Test
    void angleBracketedNameIsPrefix() {
        assertPrefix("<Rainnny> hello there", "<Rainnny> ");
    }

    /**
     * The "»" separator used by many servers ends the prefix after its trailing space.
     */
    @Test
    void guillemetSeparatorIsPrefix() {
        assertPrefix("Rainnny » Hello, my name is Bill.", "Rainnny » ");
    }

    /**
     * A ">" separator ends the prefix the same way.
     */
    @Test
    void greaterThanSeparatorIsPrefix() {
        assertPrefix("Rainnny > hello there", "Rainnny > ");
    }

    /**
     * A rank before the name is part of the prefix, and so is a name followed by a colon.
     */
    @Test
    void rankedNameWithColonIsPrefix() {
        assertPrefix("[VIP] Rainnny: hi", "[VIP] Rainnny: ");
    }

    /**
     * A rank with several words before the name is still part of the prefix.
     */
    @Test
    void multiWordRankWithColonIsPrefix() {
        assertPrefix("Rank name: hi", "Rank name: ");
    }

    /**
     * A line without a separator has no prefix, so the whole line is translated.
     */
    @Test
    void lineWithoutSeparatorHasNoPrefix() {
        assertPrefix("Hello there friend", "");
    }

    /**
     * A long leading phrase before a colon is a sentence rather than a sender name, so it is not treated as a prefix.
     */
    @Test
    void longLeadingPhraseIsNotPrefix() {
        assertPrefix("This is a very long sentence that ends: ok", "");
    }

    /**
     * Asserts the prefix length found for a chat line.
     *
     * @param plainText      the line's text without styling
     * @param expectedPrefix the prefix the line should start with, or an empty string when it has none
     */
    private static void assertPrefix(String plainText, String expectedPrefix) {
        Assertions.assertEquals(expectedPrefix.length(), SenderPrefix.of(plainText).getLength(), plainText);
        Assertions.assertEquals(expectedPrefix, plainText.substring(0, SenderPrefix.of(plainText).getLength()), plainText);
    }
}

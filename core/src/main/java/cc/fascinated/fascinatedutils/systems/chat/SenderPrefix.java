package cc.fascinated.fascinatedutils.systems.chat;

import lombok.Getter;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The sender prefix at the start of a chat line, such as "&lt;Name&gt; ", "Name » ", "Rank Name: " or "Name &gt; ". The
 * prefix is kept untranslated, so only the message text after it is sent for translation.
 */
public class SenderPrefix {
    /**
     * Matches a leading bracketed timestamp or rank, such as "[12:30] " or "[VIP] ", which servers put before the sender name.
     * Its colons are allowed, so a timestamp does not hide the name after it.
     */
    private static final String LEADING_BRACKET = "(?:\\[[^\\[\\]]{1,16}] ?)?";
    /**
     * Matches a prefix wrapped in angle brackets, such as "&lt;Name&gt; ".
     */
    private static final Pattern ANGLE_BRACKETED = Pattern.compile("^" + LEADING_BRACKET + "<[^<>]+> ");
    /**
     * Matches a prefix ended by "»", "&gt;" or ":", such as "Name » " or "Rank Name: ". The name part is capped at 32
     * characters so a sentence that happens to contain a colon is rarely taken for a sender.
     */
    private static final Pattern DELIMITED = Pattern.compile("^" + LEADING_BRACKET + "[^<>»:]{1,32}?\\s?(?:»|>|:)\\s");

    /**
     * The number of leading characters that make up the prefix, or 0 when the line has no prefix.
     */
    @Getter
    private final int length;

    /**
     * Creates a prefix that covers the given number of leading characters.
     *
     * @param length the number of leading characters that make up the prefix
     */
    private SenderPrefix(int length) {
        this.length = length;
    }

    /**
     * Finds the sender prefix at the start of a chat line's plain text.
     *
     * @param plainText the line's text without styling
     * @return the prefix found, with a length of 0 when the line has none
     */
    public static SenderPrefix of(String plainText) {
        Matcher angleMatcher = ANGLE_BRACKETED.matcher(plainText);
        if (angleMatcher.find()) {
            return new SenderPrefix(angleMatcher.end());
        }
        Matcher delimitedMatcher = DELIMITED.matcher(plainText);
        if (delimitedMatcher.find()) {
            return new SenderPrefix(delimitedMatcher.end());
        }
        return new SenderPrefix(0);
    }
}

package cc.fascinated.fascinatedutils.systems.chat.translate;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Builds and reads the HTML that carries a message's runs of text through the translation server. Each run is wrapped in a
 * {@code <span id="n">} element numbered from zero, and a reply is only accepted when it still holds every span exactly once.
 */
public class HtmlRuns {
    /**
     * Matches one span of a reply. Its text cannot hold tags, so a span that is nested or broken does not match.
     */
    private static final Pattern SPAN = Pattern.compile("<span id=\"(\\d{1,4})\">([^<]*)</span>");
    /**
     * Matches one escape the server may write in a span: the named escapes this class writes and numeric character references.
     */
    private static final Pattern ENTITY = Pattern.compile("&(amp|lt|gt|quot|#(x[0-9a-fA-F]{1,6}|[0-9]{1,7}));");

    /**
     * Wraps each run of text in its own numbered span, escaping the characters that would otherwise read as markup.
     *
     * @param runs the runs of text, in the order they appear in the message
     * @return the HTML that is sent to the translation server
     */
    public String build(List<String> runs) {
        StringBuilder markup = new StringBuilder();
        for (int index = 0; index < runs.size(); index++) {
            markup.append("<span id=\"").append(index).append("\">").append(escape(runs.get(index))).append("</span>");
        }
        return markup.toString();
    }

    /**
     * Reads the text of every span in a reply, ordered by span number. The whole reply must be spans, numbered 0 to
     * {@code runCount - 1}, each appearing once, so a span that was dropped, duplicated or moved fails the read.
     *
     * @param markup   the HTML reply from the translation server
     * @param runCount the number of runs the request was sent with
     * @return the unescaped text of each run in order, or empty when the reply does not hold exactly those spans
     */
    public Optional<List<String>> parse(String markup, int runCount) {
        Matcher matcher = SPAN.matcher(markup);
        String[] texts = new String[runCount];
        int position = 0;
        while (position < markup.length()) {
            matcher.region(position, markup.length());
            if (!matcher.lookingAt()) {
                return Optional.empty();
            }
            int index = Integer.parseInt(matcher.group(1));
            if (index >= runCount || texts[index] != null) {
                return Optional.empty();
            }
            texts[index] = unescape(matcher.group(2));
            position = matcher.end();
        }
        List<String> runs = new ArrayList<>(runCount);
        for (String text : texts) {
            if (text == null) {
                return Optional.empty();
            }
            runs.add(text);
        }
        return Optional.of(runs);
    }

    /**
     * Escapes the characters that would start markup inside a span.
     *
     * @param text the plain text of one run
     * @return the text with ampersands and angle brackets escaped
     */
    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    /**
     * Reverses {@link #escape(String)} on a span's text, and decodes numeric character references such as {@code &#39;} or
     * {@code &#x27;}. Every escape is read in one pass, so an escaped ampersand is never decoded twice.
     *
     * @param text the text between a span's tags
     * @return the plain text of the run
     */
    private static String unescape(String text) {
        Matcher matcher = ENTITY.matcher(text);
        StringBuilder decoded = new StringBuilder();
        while (matcher.find()) {
            String decodedEntity = decodeEntity(matcher.group(1), matcher.group(0));
            matcher.appendReplacement(decoded, Matcher.quoteReplacement(decodedEntity));
        }
        matcher.appendTail(decoded);
        return decoded.toString();
    }

    /**
     * Decodes one matched escape.
     *
     * @param name     the name of the escape, or {@code #} followed by its number for a numeric reference
     * @param original the escape as it appeared, kept when a numeric reference is not a Unicode code point
     * @return the character the escape stands for
     */
    private static String decodeEntity(String name, String original) {
        return switch (name) {
            case "amp" -> "&";
            case "lt" -> "<";
            case "gt" -> ">";
            case "quot" -> "\"";
            default -> {
                String digits = name.substring(1);
                int codePoint = digits.startsWith("x") ? Integer.parseInt(digits.substring(1), 16) : Integer.parseInt(digits);
                yield Character.isValidCodePoint(codePoint) ? new String(Character.toChars(codePoint)) : original;
            }
        };
    }
}

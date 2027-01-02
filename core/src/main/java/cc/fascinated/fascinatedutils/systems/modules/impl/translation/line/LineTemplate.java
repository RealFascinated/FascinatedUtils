package cc.fascinated.fascinatedutils.systems.modules.impl.translation.line;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A text line with every digit run replaced by a sentinel number, so the translator sees the same template for lines that
 * only differ in their numbers and cannot change the numbers. A line made of several styled runs keeps one template per run,
 * with the sentinels counted across all of them. The original runs are put back into the translation by position.
 */
public class LineTemplate {
    /**
     * Matches one run of ASCII digits.
     */
    private static final Pattern DIGIT_RUN = Pattern.compile("\\d+");
    /**
     * The sentinel for the first digit run. Later runs use the following numbers, so every sentinel is distinct.
     */
    private static final long SENTINEL_BASE = 9_000_000L;

    private final List<String> templatedRuns;
    private final List<String> digitRuns;

    /**
     * Creates the template of a line.
     *
     * @param templatedRuns the text of each run with its digit runs replaced by sentinels
     * @param digitRuns     the original digit runs across every run, in the order they appear in the line
     */
    private LineTemplate(List<String> templatedRuns, List<String> digitRuns) {
        this.templatedRuns = templatedRuns;
        this.digitRuns = digitRuns;
    }

    /**
     * Builds the template of a plain line.
     *
     * @param line the plain text of the line
     * @return the template that is sent to the translator, with the original digit runs kept for {@link #restore(String)}
     */
    public static LineTemplate of(String line) {
        return of(List.of(line));
    }

    /**
     * Builds the template of a line made of styled runs. Sentinels are numbered across all runs, so a sentinel identifies one
     * digit run of the whole line.
     *
     * @param runs the text of each run, in the order they appear in the line
     * @return the template of every run, with the original digit runs kept for {@link #restore(List)}
     */
    public static LineTemplate of(List<String> runs) {
        List<String> digitRuns = new ArrayList<>();
        List<String> templatedRuns = new ArrayList<>(runs.size());
        for (String run : runs) {
            Matcher matcher = DIGIT_RUN.matcher(run);
            StringBuilder templatedRun = new StringBuilder();
            while (matcher.find()) {
                matcher.appendReplacement(templatedRun, String.valueOf(SENTINEL_BASE + digitRuns.size()));
                digitRuns.add(matcher.group());
            }
            matcher.appendTail(templatedRun);
            templatedRuns.add(templatedRun.toString());
        }
        return new LineTemplate(templatedRuns, digitRuns);
    }

    /**
     * Returns the text of each run that is sent to the translator.
     *
     * @return the runs with sentinel numbers in place of their digit runs, in line order
     */
    public List<String> templatedRuns() {
        return templatedRuns;
    }

    /**
     * Returns the whole line as one text, used as the key that identifies a plain line's translation.
     *
     * @return the runs joined with sentinel numbers in place of their digit runs
     */
    public String template() {
        return String.join("", templatedRuns);
    }

    /**
     * Puts the original digit runs back into a translated single-run template.
     *
     * @param translatedTemplate the translator's output for {@link #template()}
     * @return the translated line with its original numbers, or empty when a sentinel is missing from the translation
     */
    public Optional<String> restore(String translatedTemplate) {
        return restore(List.of(translatedTemplate)).map((runs) -> runs.get(0));
    }

    /**
     * Puts the original digit runs back into each translated run. Every sentinel must survive the translation somewhere in the
     * runs, because a lost sentinel means a digit was dropped or changed and the translation cannot be trusted.
     *
     * @param translatedRuns the translator's output for each of {@link #templatedRuns()}, in the same order
     * @return the translated runs with their original numbers, or empty when the run count differs or a sentinel is missing
     */
    public Optional<List<String>> restore(List<String> translatedRuns) {
        if (translatedRuns.size() != templatedRuns.size()) {
            return Optional.empty();
        }
        boolean[] sentinelSeen = new boolean[digitRuns.size()];
        List<String> restoredRuns = new ArrayList<>(translatedRuns.size());
        for (String translatedRun : translatedRuns) {
            Matcher matcher = DIGIT_RUN.matcher(translatedRun);
            StringBuilder restored = new StringBuilder();
            while (matcher.find()) {
                String replacement = matcher.group();
                int runIndex = sentinelIndex(replacement);
                if (runIndex >= 0) {
                    sentinelSeen[runIndex] = true;
                    replacement = digitRuns.get(runIndex);
                }
                matcher.appendReplacement(restored, Matcher.quoteReplacement(replacement));
            }
            matcher.appendTail(restored);
            restoredRuns.add(restored.toString());
        }
        for (boolean seen : sentinelSeen) {
            if (!seen) {
                return Optional.empty();
            }
        }
        return Optional.of(restoredRuns);
    }

    /**
     * Finds which digit run a number stands for.
     *
     * @param digits a run of ASCII digits from the translation
     * @return the index of the digit run it is a sentinel for, or -1 when it is not a sentinel of this line
     */
    private int sentinelIndex(String digits) {
        // Longer runs cannot be a sentinel, and skipping them avoids overflowing the parse.
        if (digits.length() > 18) {
            return -1;
        }
        long value = Long.parseLong(digits) - SENTINEL_BASE;
        return value >= 0 && value < digitRuns.size() ? (int) value : -1;
    }
}

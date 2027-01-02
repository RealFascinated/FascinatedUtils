package cc.fascinated.fascinatedutils.systems.chat.translate;

import java.util.ArrayList;
import java.util.List;

/**
 * Sends a message's runs of text with their spaces, and puts each translated run back with the spaces and style it had. A run
 * that is only spaces is never sent on its own, since a span of only spaces can be dropped by the translator and a run with
 * no letters says nothing about the language. It is sent as part of the run before it, so the words on either side stay
 * apart, and it is returned to the message exactly as it was sent.
 */
public class SpacedRuns {
    /**
     * Builds the text sent for each run that has visible characters. Runs that are only spaces are appended to the run before
     * them. A leading run of spaces is not sent, because nothing comes before it that could glue to a word.
     *
     * @param runs the runs of text in the order they appear in the message
     * @return the text sent for each run with visible characters, in order
     */
    public List<String> sentTexts(List<String> runs) {
        List<StringBuilder> sentTexts = new ArrayList<>();
        for (String run : runs) {
            if (run.isBlank()) {
                if (!sentTexts.isEmpty()) {
                    sentTexts.getLast().append(run);
                }
            } else {
                sentTexts.add(new StringBuilder(run));
            }
        }
        return sentTexts.stream().map(StringBuilder::toString).toList();
    }

    /**
     * Puts the translated text of each sent run back into the message's runs. A run with visible characters takes its
     * translation wrapped in the spaces it had, so a translator that trims or keeps its spaces gives the same result. A run that
     * is only spaces is returned as it was.
     *
     * @param runs                the runs of text of the message in order
     * @param translatedSentTexts the translated text of each sent run, in the order {@link #sentTexts(List)} returned them
     * @return the text of every run in the order of {@code runs}
     */
    public List<String> restore(List<String> runs, List<String> translatedSentTexts) {
        List<String> restored = new ArrayList<>(runs.size());
        int sentIndex = 0;
        for (String run : runs) {
            if (run.isBlank()) {
                restored.add(run);
            } else {
                restored.add(wrap(run, translatedSentTexts.get(sentIndex)));
                sentIndex++;
            }
        }
        return restored;
    }

    /**
     * Puts the spaces of a run back around its translation.
     *
     * @param run             the run as the message has it, with its spaces
     * @param translatedCore  the translation of the run, which may carry spaces of its own
     * @return the translation with the run's leading and trailing spaces
     */
    private static String wrap(String run, String translatedCore) {
        String leading = run.substring(0, run.length() - run.stripLeading().length());
        String trailing = run.substring(run.stripTrailing().length());
        return leading + translatedCore.strip() + trailing;
    }
}

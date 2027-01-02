package cc.fascinated.fascinatedutils.systems.modules.impl.translation.line;

import cc.fascinated.fascinatedutils.common.collection.LRUCache;
import cc.fascinated.fascinatedutils.systems.chat.translate.ChatTranslator;
import cc.fascinated.fascinatedutils.systems.chat.translate.HtmlRuns;
import cc.fascinated.fascinatedutils.systems.chat.translate.StyledSegment;
import cc.fascinated.fascinatedutils.systems.chat.translate.TranslationLanguage;
import cc.fascinated.fascinatedutils.systems.chat.translate.TranslationPriority;
import cc.fascinated.fascinatedutils.systems.chat.translate.TranslationResult;
import cc.fascinated.fascinatedutils.systems.modules.impl.translation.PendingLineReplacements;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.Style;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

/**
 * Translates the lines of a vanilla text component, such as the tab list header and footer or a disconnect reason, line by line.
 * A line that is already translated is swapped in the call that shows the component, and a line that is still being translated
 * is swapped on a later client tick, when {@link #refresher} runs so the component is shown again. Requests go through the
 * shared request queue of the chat translator, so they share its limit. A line with several styles is sent as HTML with one
 * span per styled run, so each run keeps its colour.
 * Components that hold anything other than literal text are left as they are.
 */
public class LineTranslator {
    /**
     * The number of lines remembered before the least recently used one is dropped.
     */
    private static final int MAXIMUM_MEMO_ENTRIES = 256;
    /**
     * The number of component results remembered before the least recently used one is dropped.
     */
    private static final int MAXIMUM_RESULT_ENTRIES = 64;

    private final ChatTranslator chatTranslator;
    private final PendingLineReplacements pendingCompletions;
    /**
     * The translation of each sent line, where an empty value means the line is shown as it is. A failed request is not
     * remembered, so the next call asks again.
     */
    private final LRUCache<String, Optional<String>> memo = new LRUCache<>(MAXIMUM_MEMO_ENTRIES);
    /**
     * The result of each component that needed no request, so a surface that is drawn every frame does not parse it again.
     * Results that waited on a request are not kept, so the next call can send the request again.
     */
    private final LRUCache<Component, Component> resultByInput = new LRUCache<>(MAXIMUM_RESULT_ENTRIES);
    private final HtmlRuns htmlRuns = new HtmlRuns();
    /**
     * Memo keys with a request in flight, so a line that is set again is not sent twice.
     */
    private final Set<String> inFlightKeys = new HashSet<>();
    /**
     * Whether the translation being built asked for a line, which makes its result unsafe to keep.
     */
    private boolean requestedDuringTranslate;
    /**
     * Counts the target language changes, so a reply to a request for an older language is dropped.
     */
    private int generation;
    private Runnable refresher = () -> {};

    /**
     * Creates a line translator.
     *
     * @param chatTranslator     the translator that sends the lines to the translation server
     * @param pendingCompletions the queue that applies replies on the client tick, so they never run on the network thread
     */
    public LineTranslator(ChatTranslator chatTranslator, PendingLineReplacements pendingCompletions) {
        this.chatTranslator = chatTranslator;
        this.pendingCompletions = pendingCompletions;
    }

    /**
     * Sets the action that re-applies the header and footer after new translations arrive.
     *
     * @param refresher the action that sets the header and footer again, run on the client tick
     */
    public void setRefresher(Runnable refresher) {
        this.refresher = refresher;
    }

    /**
     * Forgets every translation and request, used when the target language changes.
     */
    public void clear() {
        memo.clear();
        resultByInput.clear();
        inFlightKeys.clear();
        generation++;
    }

    /**
     * Runs the refresher, used when the settings that decide the translation change.
     */
    public void refresh() {
        refresher.run();
    }

    /**
     * Translates every line of a header or footer that has a translation ready, and requests the rest.
     *
     * @param original the header or footer as the game sent it
     * @param target   the language the lines are translated into
     * @return the component to show, the same instance as {@code original} when no line changed
     */
    public Component translate(Component original, TranslationLanguage target) {
        Component remembered = resultByInput.get(original);
        if (remembered != null) {
            return remembered;
        }
        Optional<List<List<StyledSegment<Style>>>> parsedLines = linesOf(original);
        if (parsedLines.isEmpty()) {
            return original;
        }
        List<List<StyledSegment<Style>>> lines = parsedLines.get();
        requestedDuringTranslate = false;
        boolean changed = false;
        List<List<StyledSegment<Style>>> shownLines = new ArrayList<>(lines.size());
        for (List<StyledSegment<Style>> line : lines) {
            Optional<List<StyledSegment<Style>>> translatedLine = translateLine(line, target);
            if (translatedLine.isPresent()) {
                shownLines.add(translatedLine.get());
                changed = true;
            } else {
                shownLines.add(line);
            }
        }
        Component result = changed ? componentOf(shownLines) : original;
        if (!requestedDuringTranslate) {
            resultByInput.put(original, result);
        }
        return result;
    }

    /**
     * Returns the translated form of one line when it is known, and requests it when it is not. A line with one style is
     * translated as plain text, and a line with several styles is translated run by run so every run keeps its style. Leading and
     * trailing spaces of each run are not sent, and are put back around its translation.
     *
     * @param line   the segments of the line
     * @param target the language the line is translated into
     * @return the translated segments, or empty when the line is shown as it is
     */
    private Optional<List<StyledSegment<Style>>> translateLine(List<StyledSegment<Style>> line, TranslationLanguage target) {
        List<StyledSegment<Style>> runs = StyledSegment.mergeRuns(line);
        if (!hasLetter(runs)) {
            return Optional.empty();
        }
        LineTemplate lineTemplate = LineTemplate.of(runs.stream().map(StyledSegment::text).toList());
        List<String> templatedRuns = lineTemplate.templatedRuns();
        List<RunEdges> edges = templatedRuns.stream().map(RunEdges::of).toList();
        List<String> sentRuns = edges.stream().map(RunEdges::core).filter((core) -> !core.isEmpty()).toList();
        boolean plain = runs.size() == 1;
        String memoKey = plain ? sentRuns.getFirst() : htmlRuns.build(sentRuns);

        Optional<Optional<String>> knownTranslation = Optional.ofNullable(memo.get(memoKey));
        if (knownTranslation.isPresent()) {
            return knownTranslation.get()
                    .flatMap((translatedSent) -> translatedRunsOf(translatedSent, plain, sentRuns.size()))
                    .flatMap((translatedSentRuns) -> lineTemplate.restore(reattachEdges(edges, translatedSentRuns)))
                    .map((texts) -> StyledSegment.withTexts(runs, texts));
        }
        requestTranslation(memoKey, () -> plain
                ? chatTranslator.translate(sentRuns.getFirst(), target, TranslationPriority.LIVE)
                : chatTranslator.translateHtmlRuns(sentRuns, target, TranslationPriority.LIVE));
        return Optional.empty();
    }

    /**
     * Reads the translated text of each sent run from a remembered translation.
     *
     * @param translatedSent the remembered translation, which is plain text for one run and HTML for several
     * @param plain          whether the line was sent as plain text
     * @param sentRunCount   the number of runs that were sent
     * @return the translated text of each sent run, or empty when the translation does not hold every run
     */
    private Optional<List<String>> translatedRunsOf(String translatedSent, boolean plain, int sentRunCount) {
        if (plain) {
            return Optional.of(List.of(translatedSent));
        }
        return htmlRuns.parse(translatedSent, sentRunCount);
    }

    /**
     * Puts the leading and trailing spaces of each run back around its translation. A run that was only spaces was not sent, so
     * it is returned as it was.
     *
     * @param edges              the runs of the line with their spaces
     * @param translatedSentRuns the translated text of each run that was sent, in order
     * @return the text of every run, ready for the template to restore its numbers
     */
    private static List<String> reattachEdges(List<RunEdges> edges, List<String> translatedSentRuns) {
        List<String> runTexts = new ArrayList<>(edges.size());
        int sentIndex = 0;
        for (RunEdges runEdges : edges) {
            if (runEdges.core().isEmpty()) {
                runTexts.add(runEdges.original());
            } else {
                runTexts.add(runEdges.wrap(translatedSentRuns.get(sentIndex)));
                sentIndex++;
            }
        }
        return runTexts;
    }

    /**
     * Sends a line to the translator when no request for it is in flight. The reply is remembered when it is an answer and
     * applied on the next client tick. A failed request is not remembered, so the line is asked for again the next time it is set.
     *
     * @param memoKey   the key the reply is stored under, which is the line's text or its HTML form
     * @param translate the request that sends the line to the translator
     */
    private void requestTranslation(String memoKey, Supplier<CompletableFuture<TranslationResult>> translate) {
        requestedDuringTranslate = true;
        if (inFlightKeys.contains(memoKey)) {
            return;
        }
        inFlightKeys.add(memoKey);
        int requestGeneration = generation;
        pendingCompletions.schedule(translate.get(), (result) -> {
            if (requestGeneration != generation) {
                return;
            }
            inFlightKeys.remove(memoKey);
            switch (result) {
                case TranslationResult.Translated translated -> {
                    memo.put(memoKey, Optional.of(translated.text()));
                    // Results kept from before this translation may show the line in its original form, so they are dropped.
                    resultByInput.clear();
                    refresher.run();
                }
                case TranslationResult.Untranslated untranslated -> memo.put(memoKey, Optional.empty());
                case TranslationResult.Failed failed -> {
                }
            }
        });
    }

    /**
     * The spaces around the text of one run. Only the text between them is sent to the translator.
     *
     * @param original the run's text as the line has it
     * @param leading  the spaces before the text
     * @param core     the text without its leading and trailing spaces, empty when the run is only spaces
     * @param trailing the spaces after the text
     */
    private record RunEdges(String original, String leading, String core, String trailing) {
        /**
         * Splits a run into its spaces and the text between them.
         *
         * @param text the run's text
         * @return the run's edges
         */
        static RunEdges of(String text) {
            String core = text.strip();
            if (core.isEmpty()) {
                return new RunEdges(text, "", "", "");
            }
            int leadingLength = text.length() - text.stripLeading().length();
            String leading = text.substring(0, leadingLength);
            String trailing = text.substring(leadingLength + core.length());
            return new RunEdges(text, leading, core, trailing);
        }

        /**
         * Puts the spaces back around a translation of the text.
         *
         * @param translatedCore the translated text, which may carry spaces of its own
         * @return the translation with the run's leading and trailing spaces
         */
        String wrap(String translatedCore) {
            return leading + translatedCore.strip() + trailing;
        }
    }

    /**
     * Splits a component tree into lines of segments. Line breaks in the text start a new line.
     *
     * @param root the component to split
     * @return the lines in order, or empty when the tree holds a component that is not literal text
     */
    private static Optional<List<List<StyledSegment<Style>>>> linesOf(Component root) {
        List<List<StyledSegment<Style>>> lines = new ArrayList<>();
        lines.add(new ArrayList<>());
        return collect(root, Style.empty(), lines) ? Optional.of(lines) : Optional.empty();
    }

    /**
     * Builds a component from lines of segments, joined by line breaks.
     *
     * @param lines the lines to join
     * @return the component with each segment drawn in its style
     */
    private static Component componentOf(List<List<StyledSegment<Style>>> lines) {
        TextComponent.Builder builder = Component.text();
        for (int lineIndex = 0; lineIndex < lines.size(); lineIndex++) {
            if (lineIndex > 0) {
                builder.append(Component.text("\n"));
            }
            for (StyledSegment<Style> segment : lines.get(lineIndex)) {
                builder.append(Component.text(segment.text(), segment.style()));
            }
        }
        return builder.build();
    }

    /**
     * Checks whether a line has a letter, since numbers and symbols alone are not worth translating.
     *
     * @param runs the runs of the line
     * @return true when at least one run contains a letter
     */
    private static boolean hasLetter(List<StyledSegment<Style>> runs) {
        return runs.stream().anyMatch((run) -> run.text().chars().anyMatch(Character::isLetter));
    }

    /**
     * Walks a component tree depth first, adding its text to the lines. A child inherits the style of its parent where it has none.
     *
     * @param node        the component being read
     * @param parentStyle the style the node inherits
     * @param lines       the lines being filled, the last line is the one text is added to
     * @return false when a component is not literal text, so the tree cannot be translated line by line
     */
    private static boolean collect(Component node, Style parentStyle, List<List<StyledSegment<Style>>> lines) {
        if (!(node instanceof TextComponent textComponent)) {
            return false;
        }
        Style style = node.style().merge(parentStyle, Style.Merge.Strategy.IF_ABSENT_ON_TARGET);
        String[] parts = textComponent.content().split("\n", -1);
        for (int partIndex = 0; partIndex < parts.length; partIndex++) {
            if (partIndex > 0) {
                lines.add(new ArrayList<>());
            }
            if (!parts[partIndex].isEmpty()) {
                lines.getLast().add(new StyledSegment<>(style, parts[partIndex]));
            }
        }
        for (Component child : node.children()) {
            if (!collect(child, style, lines)) {
                return false;
            }
        }
        return true;
    }
}

package cc.fascinated.fascinatedutils.systems.chat.translate;

import java.util.ArrayList;
import java.util.List;

/**
 * A stretch of text drawn in one style, where the style type is the platform's own, such as an Adventure or a vanilla style.
 * The run splitting is shared here so every translated surface splits a text the same way.
 *
 * @param <S>   the style type the text is drawn with
 * @param style the style the text is drawn with
 * @param text  the text, which never contains a line break
 */
public record StyledSegment<S>(S style, String text) {
    /**
     * Joins adjacent segments that share a style, so the runs are the stretches drawn in one style each.
     *
     * @param <S>      the style type the text is drawn with
     * @param segments the segments in order
     * @return the runs in order
     */
    public static <S> List<StyledSegment<S>> mergeRuns(List<StyledSegment<S>> segments) {
        List<StyledSegment<S>> runs = new ArrayList<>();
        for (StyledSegment<S> segment : segments) {
            int lastIndex = runs.size() - 1;
            if (lastIndex >= 0 && runs.get(lastIndex).style().equals(segment.style())) {
                runs.set(lastIndex, new StyledSegment<>(segment.style(), runs.get(lastIndex).text() + segment.text()));
            } else {
                runs.add(segment);
            }
        }
        return runs;
    }

    /**
     * Drops the first characters of a message, such as its sender prefix, and merges what is left into runs. A segment that
     * crosses the boundary keeps the part after it.
     *
     * @param <S>          the style type the text is drawn with
     * @param segments     the segments of the whole message in order
     * @param prefixLength the number of leading characters to drop
     * @return the runs of the text after the prefix, in order
     */
    public static <S> List<StyledSegment<S>> afterPrefix(List<StyledSegment<S>> segments, int prefixLength) {
        List<StyledSegment<S>> body = new ArrayList<>();
        int consumed = 0;
        for (StyledSegment<S> segment : segments) {
            int bodyStart = Math.max(0, prefixLength - consumed);
            consumed += segment.text().length();
            if (bodyStart < segment.text().length()) {
                body.add(new StyledSegment<>(segment.style(), segment.text().substring(bodyStart)));
            }
        }
        return mergeRuns(body);
    }

    /**
     * Pairs translated texts with the styles of the runs they replace, so each translated run keeps its style.
     *
     * @param <S>   the style type the text is drawn with
     * @param runs  the runs whose styles are kept
     * @param texts the translated text of each run, in the same order
     * @return one segment per run with its translated text
     */
    public static <S> List<StyledSegment<S>> withTexts(List<StyledSegment<S>> runs, List<String> texts) {
        List<StyledSegment<S>> segments = new ArrayList<>(runs.size());
        for (int runIndex = 0; runIndex < runs.size(); runIndex++) {
            segments.add(new StyledSegment<>(runs.get(runIndex).style(), texts.get(runIndex)));
        }
        return segments;
    }
}

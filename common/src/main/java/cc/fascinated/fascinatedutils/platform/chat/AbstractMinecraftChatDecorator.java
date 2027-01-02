package cc.fascinated.fascinatedutils.platform.chat;

import cc.fascinated.fascinatedutils.platform.client.chat.ChatDecorator;
import cc.fascinated.fascinatedutils.platform.gui.text.MinecraftTextLine;
import cc.fascinated.fascinatedutils.platform.gui.text.TextLine;
import cc.fascinated.fascinatedutils.systems.chat.translate.StyledSegment;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;

/**
 * Decorates chat using native component visits so the original text styles are preserved. The visit of the vanilla
 * component tree changed its method name and return type between versions, so each version supplies it through
 * {@link #visitSegments(Component, BiConsumer)}.
 */
public abstract class AbstractMinecraftChatDecorator implements ChatDecorator {
    /**
     * Translation key of the tooltip label of a translation whose source language is unknown.
     */
    private static final String TRANSLATED_TOOLTIP_KEY = "alumite.module.translation.chat.translated_tooltip";
    /**
     * Translation key of the tooltip label of a translation, which names the language it was translated from.
     */
    private static final String TRANSLATED_FROM_TOOLTIP_KEY = "alumite.module.translation.chat.translated_from_tooltip";

    @Override
    public TextLine decorate(TextLine message, String timestamp, int duplicateCount, String mention, int mentionColor) {
        Component original = ((MinecraftTextLine) message).getContents();
        Component result = original;
        if (mention != null && !mention.isBlank()) {
            result = highlightMentions(result, message.plain(), mention, mentionColor);
        }
        if (duplicateCount > 1) {
            result = Component.empty().append(result)
                    .append(Component.literal(" [x" + duplicateCount + "]").withStyle(ChatFormatting.GRAY));
        }
        if (!timestamp.isEmpty()) {
            result = Component.empty().append(Component.literal("[" + timestamp + "] ").withStyle(ChatFormatting.GRAY))
                    .append(result);
        }
        return result == original ? message : new MinecraftTextLine(result);
    }

    @Override
    public List<String> bodyRuns(TextLine original, int prefixLength) {
        Component contents = ((MinecraftTextLine) original).getContents();
        return StyledSegment.afterPrefix(segmentsOf(contents), prefixLength).stream().map(StyledSegment::text).toList();
    }

    @Override
    public TextLine translated(TextLine original, int prefixLength, List<String> translatedRuns, boolean showMarker, @Nullable String sourceLanguage) {
        Component contents = ((MinecraftTextLine) original).getContents();
        HoverEvent tooltipHover = new HoverEvent.ShowText(translatedTooltip(contents, sourceLanguage));
        MutableComponent result = Component.empty();
        int[] consumed = {0};
        visitSegments(contents, (style, text) -> {
            int segmentStart = consumed[0];
            consumed[0] += text.length();
            if (segmentStart < prefixLength) {
                int prefixEnd = Math.min(text.length(), prefixLength - segmentStart);
                result.append(Component.literal(text.substring(0, prefixEnd)).setStyle(style));
            }
        });
        List<StyledSegment<Style>> bodyRuns = StyledSegment.afterPrefix(segmentsOf(contents), prefixLength);
        for (StyledSegment<Style> bodyRun : StyledSegment.withTexts(bodyRuns, translatedRuns)) {
            // With a marker, the tooltip is only on the marker so the body keeps its own hover and click styles.
            // Without one, a run with no hover of its own carries the tooltip.
            Style runStyle = !showMarker && bodyRun.style().getHoverEvent() == null
                    ? bodyRun.style().withHoverEvent(tooltipHover)
                    : bodyRun.style();
            result.append(Component.literal(bodyRun.text()).setStyle(runStyle));
        }
        if (showMarker) {
            result.append(Component.literal(" ").setStyle(Style.EMPTY.withColor(ChatFormatting.GRAY)));
            result.append(Component.literal(TranslatedTooltip.GLOBE).setStyle(Style.EMPTY.withFont(TranslatedTooltip.GLOBE_FONT).withColor(ChatFormatting.GRAY).withHoverEvent(tooltipHover)));
        }
        return new MinecraftTextLine(result);
    }

    /**
     * Builds the tooltip of a translated message: the header naming the language it was translated from, a blank line, then the
     * original message with its own styles, so the player can read what was sent.
     *
     * @param original       the message as the game sent it
     * @param sourceLanguage the name of the language the message was detected as, or null when it is unknown
     * @return the tooltip
     */
    private static Component translatedTooltip(Component original, @Nullable String sourceLanguage) {
        MutableComponent label = sourceLanguage == null
                ? Component.translatable(TRANSLATED_TOOLTIP_KEY)
                : Component.translatable(TRANSLATED_FROM_TOOLTIP_KEY, sourceLanguage);
        return Component.empty()
                .append(TranslatedTooltip.header(label))
                .append(Component.literal("\n\n"))
                .append(original);
    }

    /**
     * Visits every styled text segment of a component tree in order, starting from an empty style.
     *
     * @param contents       the component tree to visit
     * @param segmentVisitor receives the style and the text of each segment
     */
    protected abstract void visitSegments(Component contents, BiConsumer<Style, String> segmentVisitor);

    /**
     * Collects every styled text segment of a component tree in order, so the runs can be split from them.
     *
     * @param contents the component tree to read
     * @return the segments in order
     */
    private List<StyledSegment<Style>> segmentsOf(Component contents) {
        List<StyledSegment<Style>> segments = new ArrayList<>();
        visitSegments(contents, (style, text) -> segments.add(new StyledSegment<>(style, text)));
        return segments;
    }

    private Component highlightMentions(Component contents, String plainText, String username, int mentionColor) {
        String lowerText = plainText.toLowerCase(Locale.ROOT);
        String lowerName = username.toLowerCase(Locale.ROOT);
        int senderEnd = senderPrefixEnd(plainText);
        if (lowerText.indexOf(lowerName, senderEnd) < 0) {
            return contents;
        }

        TextColor color = TextColor.fromRgb(mentionColor & 0xFFFFFF);
        MutableComponent rebuilt = Component.empty();
        int[] consumed = {0};
        visitSegments(contents, (style, text) -> {
            int segmentStart = consumed[0];
            consumed[0] += text.length();
            int cursor = 0;
            while (cursor < text.length()) {
                int match = lowerText.indexOf(lowerName, Math.max(segmentStart + cursor, senderEnd)) - segmentStart;
                if (match < cursor || match >= text.length() || match + lowerName.length() > text.length()) {
                    break;
                }
                if (match > cursor) {
                    rebuilt.append(Component.literal(text.substring(cursor, match)).setStyle(style));
                }
                rebuilt.append(Component.literal(text.substring(match, match + lowerName.length())).setStyle(style.withColor(color).withBold(true)));
                cursor = match + lowerName.length();
            }
            if (cursor < text.length()) {
                rebuilt.append(Component.literal(text.substring(cursor)).setStyle(style));
            }
        });
        return rebuilt;
    }

    /**
     * Finds where a "Name: message" or "&lt;Name&gt; message" sender prefix ends, so the sender's own name is not highlighted.
     */
    private static int senderPrefixEnd(String plainText) {
        int colon = plainText.indexOf(": ");
        int bracket = plainText.indexOf("> ");
        if (colon < 0 && bracket < 0) {
            return 0;
        }
        int end = colon < 0 ? bracket : bracket < 0 ? colon : Math.min(colon, bracket);
        return end + 2;
    }
}

package cc.fascinated.fascinatedutils.platform.chat;

import cc.fascinated.fascinatedutils.platform.client.chat.ChatDecorator;
import cc.fascinated.fascinatedutils.platform.gui.text.MinecraftTextLine;
import cc.fascinated.fascinatedutils.platform.gui.text.TextLine;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;

import java.util.Locale;
import java.util.Optional;

/**
 * Decorates chat using native component visits so the original text styles are preserved.
 */
public class MinecraftChatDecorator implements ChatDecorator {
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

    private Component highlightMentions(Component contents, String plainText, String username, int mentionColor) {
        if (username == null || username.isBlank()) {
            return contents;
        }
        String lowerText = plainText.toLowerCase(Locale.ROOT);
        String lowerName = username.toLowerCase(Locale.ROOT);
        int senderEnd = senderPrefixEnd(plainText);
        if (lowerText.indexOf(lowerName, senderEnd) < 0) {
            return contents;
        }

        TextColor color = TextColor.fromRgb(mentionColor & 0xFFFFFF);
        MutableComponent rebuilt = Component.empty();
        int[] consumed = {0};
        contents.visitWithoutResult((style, text) -> {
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
            return Optional.empty();
        }, Style.EMPTY);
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

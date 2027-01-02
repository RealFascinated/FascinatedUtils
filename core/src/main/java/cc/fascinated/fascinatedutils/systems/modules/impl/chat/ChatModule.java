package cc.fascinated.fascinatedutils.systems.modules.impl.chat;

import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.platform.client.chat.ChatDecorator;
import cc.fascinated.fascinatedutils.platform.client.chat.ChatLog;
import cc.fascinated.fascinatedutils.platform.client.session.SessionService;
import cc.fascinated.fascinatedutils.platform.gui.text.TextLine;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.common.color.SettingColor;
import cc.fascinated.fascinatedutils.common.setting.impl.BooleanSetting;
import cc.fascinated.fascinatedutils.common.setting.impl.ColorSetting;
import cc.fascinated.fascinatedutils.systems.chat.ChatHistory;
import cc.fascinated.fascinatedutils.systems.modules.Module;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleCategory;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleId;
import cc.fascinated.fascinatedutils.systems.settings.Settings;
import lombok.AccessLevel;
import lombok.Getter;

import java.time.LocalTime;
import java.nio.file.Path;
import cc.fascinated.fascinatedutils.platform.client.view.ClientView;

@Getter
public class ChatModule extends Module {
    private final ChatLog chatLog;
    private final SessionService session;

    private final BooleanSetting timestamps = BooleanSetting.builder().id("timestamps").defaultValue(true).build();
    private final BooleanSetting stackDuplicates = BooleanSetting.builder().id("stack_duplicates").defaultValue(true).build();
    private final BooleanSetting highlightMentions = BooleanSetting.builder().id("highlight_mentions").defaultValue(true).build();
    private final ColorSetting mentionColor = ColorSetting.builder().id("mention_color").defaultValue(new SettingColor(255, 170, 0, 255)).build();
    private final BooleanSetting chatSearch = BooleanSetting.builder().id("chat_search").defaultValue(true).build();
    private final BooleanSetting saveHistory = BooleanSetting.builder().id("save_history").defaultValue(true).build();

    @Getter
    private final ChatHistory history;
    @Getter(AccessLevel.NONE)
    private final ChatDecorator decorator;
    @Getter(AccessLevel.NONE)
    private final Settings settings;
    @Getter(AccessLevel.NONE)
    private String lastPlainText = "";
    @Getter(AccessLevel.NONE)
    private TextLine lastShownMessage;
    @Getter(AccessLevel.NONE)
    private int duplicateCount = 1;
    @Getter(AccessLevel.NONE)
    private Decoration lastDecoration = Decoration.NONE;

    /**
     * The decorations applied to a shown chat line, captured when the line was shown so a later replacement keeps them.
     *
     * @param timestamp      the formatted time, or an empty string to omit it
     * @param duplicateCount the count including this message, with a single message left unmarked
     * @param mention        the name to highlight, or an empty string to leave mentions unchanged
     * @param mentionColor   the ARGB color for highlighted mentions
     */
    public record Decoration(String timestamp, int duplicateCount, String mention, int mentionColor) {
        /**
         * Leaves a message undecorated, used when the chat module is off.
         */
        public static final Decoration NONE = new Decoration("", 1, "", 0);
    }

    public ChatModule(Translator translator, Path dataDirectory, ChatDecorator decorator, ChatLog chatLog, SessionService session, ClientView clientView, Settings settings) {
        super(translator, ModuleId.CHAT, ModUiTextures.MESSAGES, ModuleCategory.GENERAL);
        this.settings = settings;
        this.chatLog = chatLog;
        this.session = session;
        this.decorator = decorator;
        history = new ChatHistory(dataDirectory, clientView, chatLog);
        addSetting(timestamps);
        addSetting(stackDuplicates);
        addSetting(highlightMentions);
        addSetting(mentionColor);
        addSetting(chatSearch);
        addSetting(saveHistory);
        highlightMentions.addSubSetting(mentionColor);
    }

    /**
     * Applies stacking, mention highlights and timestamps to an incoming chat message, and records it for the saved history.
     *
     * @param contents the original message
     * @return the message to show, the same instance when nothing changed
     */
    public TextLine transform(TextLine contents) {
        String plainText = contents.plain();
        boolean stacked = stackIfDuplicate(plainText);

        String mention = highlightMentions.isEnabled() ? session.username() : "";
        String timestamp = timestamps.isEnabled() ? settings.getTimeFormat().getValue().format(LocalTime.now()) : "";
        lastDecoration = new Decoration(timestamp, duplicateCount, mention, mentionColor.getResolvedArgb());
        TextLine result = decorate(contents, lastDecoration);

        if (saveHistory.isEnabled()) {
            if (stacked) {
                history.replaceLast(result);
            } else {
                history.record(result);
            }
        }
        lastShownMessage = result;
        return result;
    }

    /**
     * Applies the given decorations to a line, without stacking, recording or changing the shown state.
     *
     * @param line       the line to decorate
     * @param decoration the decorations to apply
     * @return the decorated line, the same instance when nothing changed
     */
    public TextLine decorate(TextLine line, Decoration decoration) {
        return decorator.decorate(line, decoration.timestamp(), decoration.duplicateCount(), decoration.mention(), decoration.mentionColor());
    }

    /**
     * Returns the decorations of the most recently shown message, so a replacement of that message can keep them.
     *
     * @return the decorations of the last shown message, or {@link Decoration#NONE} when the chat module is off
     */
    public Decoration getLastDecoration() {
        return isEnabled() ? lastDecoration : Decoration.NONE;
    }

    /**
     * Points the stacking state at a replacement of the last shown message, so a repeat still stacks onto the replacement.
     * Does nothing when {@code previous} is no longer the last shown message.
     *
     * @param previous    the line that was shown
     * @param replacement the line that replaced it
     */
    public void replaceShownMessage(TextLine previous, TextLine replacement) {
        if (lastShownMessage == previous) {
            lastShownMessage = replacement;
        }
    }

    /**
     * Removes the previously shown copy when this message repeats it, so the repeat is counted instead of listed again.
     *
     * @param plainText the message's text without styling
     * @return whether the message was stacked onto the previous one
     */
    private boolean stackIfDuplicate(String plainText) {
        boolean sameAsLast = stackDuplicates.isEnabled() && !plainText.isBlank() && plainText.equals(lastPlainText);
        lastPlainText = plainText;
        if (sameAsLast && lastShownMessage != null && chatLog.newestIs(lastShownMessage)) {
            chatLog.removeNewest();
            duplicateCount++;
            return true;
        }
        duplicateCount = 1;
        return false;
    }

}

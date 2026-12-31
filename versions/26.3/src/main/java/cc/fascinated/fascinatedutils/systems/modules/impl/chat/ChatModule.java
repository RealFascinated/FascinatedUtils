package cc.fascinated.fascinatedutils.systems.modules.impl.chat;

import cc.fascinated.fascinatedutils.platform.client.ChatDecorator;
import cc.fascinated.fascinatedutils.platform.gui.TextLine;
import cc.fascinated.fascinatedutils.platform.gui.MinecraftTextLine;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.common.color.SettingColor;
import cc.fascinated.fascinatedutils.common.setting.impl.BooleanSetting;
import cc.fascinated.fascinatedutils.common.setting.impl.ColorSetting;
import cc.fascinated.fascinatedutils.mixininterface.ChatComponentAccess;
import cc.fascinated.fascinatedutils.systems.chat.ChatHistory;
import cc.fascinated.fascinatedutils.systems.modules.Module;
import cc.fascinated.fascinatedutils.systems.modules.ModuleCategory;
import cc.fascinated.fascinatedutils.systems.modules.ModuleId;
import cc.fascinated.fascinatedutils.systems.settings.Settings;
import lombok.AccessLevel;
import lombok.Getter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.chat.GuiMessage;

import java.time.LocalTime;
import java.util.List;
import java.nio.file.Path;

@Getter
public class ChatModule extends Module {
    private final BooleanSetting timestamps = BooleanSetting.builder().id("timestamps").defaultValue(true).build();
    private final BooleanSetting stackDuplicates = BooleanSetting.builder().id("stack_duplicates").defaultValue(true).build();
    private final BooleanSetting highlightMentions = BooleanSetting.builder().id("highlight_mentions").defaultValue(true).build();
    private final ColorSetting mentionColor = ColorSetting.builder().id("mention_color").defaultValue(new SettingColor(255, 170, 0, 255)).build();
    private final BooleanSetting chatSearch = BooleanSetting.builder().id("chat_search").defaultValue(true).build();
    private final BooleanSetting saveHistory = BooleanSetting.builder().id("save_history").defaultValue(true).build();

    @Getter(AccessLevel.NONE)
    private final ChatHistory history;
    @Getter(AccessLevel.NONE)
    private final ChatDecorator decorator;
    @Getter(AccessLevel.NONE)
    private String lastPlainText = "";
    @Getter(AccessLevel.NONE)
    private TextLine lastShownMessage;
    @Getter(AccessLevel.NONE)
    private int duplicateCount = 1;

    public ChatModule(Translator translator, Path dataDirectory, ChatDecorator decorator) {
        super(translator, ModuleId.CHAT, "Chat", ModuleCategory.GENERAL);
        this.decorator = decorator;
        history = new ChatHistory(dataDirectory);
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
     * @param chat     the chat component the message is being added to
     * @return the message to show, the same instance when nothing changed
     */
    public TextLine transform(TextLine contents, ChatComponentAccess chat) {
        String plainText = contents.plain();
        boolean stacked = stackIfDuplicate(plainText, chat);

        String mention = highlightMentions.isEnabled() ? Minecraft.getInstance().getUser().getName() : "";
        String timestamp = timestamps.isEnabled() ? Settings.INSTANCE.getTimeFormat().getValue().format(LocalTime.now()) : "";
        TextLine result = decorator.decorate(contents, timestamp, duplicateCount, mention, mentionColor.getResolvedArgb());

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

    private boolean stackIfDuplicate(String plainText, ChatComponentAccess chat) {
        boolean sameAsLast = stackDuplicates.isEnabled() && !plainText.isBlank() && plainText.equals(lastPlainText);
        List<GuiMessage> allMessages = chat.alumite$getAllMessages();
        lastPlainText = plainText;
        if (sameAsLast && lastShownMessage != null && !allMessages.isEmpty() && allMessages.getFirst().content() == ((MinecraftTextLine) lastShownMessage).getContents()) {
            chat.alumite$removeNewestMessage();
            duplicateCount++;
            return true;
        }
        duplicateCount = 1;
        return false;
    }

}

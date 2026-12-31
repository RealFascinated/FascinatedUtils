package cc.fascinated.fascinatedutils.platform.chat;

import cc.fascinated.fascinatedutils.mixininterface.ChatComponentAccess;
import cc.fascinated.fascinatedutils.platform.client.ChatLog;
import cc.fascinated.fascinatedutils.platform.gui.MinecraftTextLine;
import cc.fascinated.fascinatedutils.platform.gui.TextLine;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.chat.GuiMessage;

import java.util.List;

/**
 * Edits the vanilla HUD chat through {@link ChatComponentAccess}. This is the only place the chat component is cast.
 */
public class MinecraftChatLog implements ChatLog {

    private static ChatComponentAccess chat() {
        return (ChatComponentAccess) Minecraft.getInstance().gui.hud.getChat();
    }

    @Override
    public void refresh() {
        chat().alumite$refreshTrimmedMessages();
    }

    @Override
    public void removeNewest() {
        chat().alumite$removeNewestMessage();
    }

    @Override
    public boolean newestIs(TextLine line) {
        List<GuiMessage> allMessages = chat().alumite$getAllMessages();
        return !allMessages.isEmpty() && allMessages.getFirst().content() == ((MinecraftTextLine) line).getContents();
    }

    @Override
    public void addDirect(TextLine line) {
        chat().alumite$addDirect(((MinecraftTextLine) line).getContents());
    }

    @Override
    public void addSessionMarker() {
        MinecraftChatHistoryText.addSessionMarker(chat());
    }
}

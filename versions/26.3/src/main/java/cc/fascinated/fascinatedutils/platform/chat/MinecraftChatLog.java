package cc.fascinated.fascinatedutils.platform.chat;

import cc.fascinated.fascinatedutils.platform.hud.HudAccess;
import cc.fascinated.fascinatedutils.mixininterface.gui.ChatComponentAccess;
import cc.fascinated.fascinatedutils.platform.client.chat.ChatLog;
import cc.fascinated.fascinatedutils.platform.gui.text.MinecraftTextLine;
import cc.fascinated.fascinatedutils.platform.gui.text.TextLine;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.ChatFormatting;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;

import java.util.List;
import java.util.Optional;

/**
 * Edits the vanilla HUD chat through {@link ChatComponentAccess}. This is the only place the chat component is cast.
 */
public class MinecraftChatLog implements ChatLog {

    private static ChatComponentAccess chat() {
        return (ChatComponentAccess) HudAccess.chat();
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
    public boolean replaceLine(TextLine line, TextLine replacement) {
        return chat().alumite$replaceMessage(((MinecraftTextLine) line).getContents(), ((MinecraftTextLine) replacement).getContents());
    }

    @Override
    public void addDirect(TextLine line) {
        chat().alumite$addDirect(((MinecraftTextLine) line).getContents());
    }

    @Override
    public void addSessionMarker() {
        chat().alumite$addDirect(Component.translatable("alumite.module.chat.previous_session")
                .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
    }

    @Override
    public Optional<String> encode(TextLine line) {
        return ComponentSerialization.CODEC.encodeStart(JsonOps.INSTANCE, ((MinecraftTextLine) line).getContents())
                .result()
                .map(JsonElement::toString);
    }

    @Override
    public Optional<TextLine> decode(String json) {
        JsonElement element;
        try {
            element = JsonParser.parseString(json);
        } catch (JsonParseException exception) {
            return Optional.empty();
        }
        return ComponentSerialization.CODEC.parse(JsonOps.INSTANCE, element).result().map(MinecraftTextLine::new);
    }
}

package cc.fascinated.fascinatedutils.platform.chat;

import cc.fascinated.fascinatedutils.mixininterface.ChatComponentAccess;
import cc.fascinated.fascinatedutils.platform.gui.MinecraftTextLine;
import cc.fascinated.fascinatedutils.platform.gui.TextLine;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;

import java.util.Optional;

/**
 * Reads, writes, and replays the native text format used by saved chat history.
 */
public class MinecraftChatHistoryText {
    public static Optional<JsonElement> encode(TextLine line) {
        return ComponentSerialization.CODEC.encodeStart(JsonOps.INSTANCE, ((MinecraftTextLine) line).getContents()).result();
    }

    public static Optional<TextLine> decode(JsonElement json) {
        return ComponentSerialization.CODEC.parse(JsonOps.INSTANCE, json).result().map(MinecraftTextLine::new);
    }

    public static void replay(ChatComponentAccess chat, TextLine line) {
        chat.alumite$addDirect(((MinecraftTextLine) line).getContents());
    }

    public static void addSessionMarker(ChatComponentAccess chat) {
        chat.alumite$addDirect(Component.translatable("alumite.module.chat.previous_session")
                .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
    }
}

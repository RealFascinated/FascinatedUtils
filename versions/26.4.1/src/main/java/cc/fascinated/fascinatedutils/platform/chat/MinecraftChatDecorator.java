package cc.fascinated.fascinatedutils.platform.chat;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;

import java.util.Optional;
import java.util.function.BiConsumer;

/**
 * Visits chat components through the {@code visitWithoutResult} method of Minecraft 26.4.1.
 */
public class MinecraftChatDecorator extends AbstractMinecraftChatDecorator {
    @Override
    protected void visitSegments(Component contents, BiConsumer<Style, String> segmentVisitor) {
        contents.visitWithoutResult((style, text) -> {
            segmentVisitor.accept(style, text);
            return Optional.empty();
        }, Style.EMPTY);
    }
}

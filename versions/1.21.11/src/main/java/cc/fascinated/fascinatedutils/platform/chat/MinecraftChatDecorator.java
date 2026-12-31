package cc.fascinated.fascinatedutils.platform.chat;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;

import java.util.Optional;
import java.util.function.BiConsumer;

/**
 * Visits chat components through the {@code visit} method of Minecraft 1.21.11 through 26.3.
 */
public class MinecraftChatDecorator extends AbstractMinecraftChatDecorator {
    @Override
    protected void visitSegments(Component contents, BiConsumer<Style, String> segmentVisitor) {
        contents.visit((style, text) -> {
            segmentVisitor.accept(style, text);
            return Optional.empty();
        }, Style.EMPTY);
    }
}

package cc.fascinated.fascinatedutils.mixininterface.gui;

import net.minecraft.client.GuiMessage;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.function.Predicate;

/**
 * Accessor for private {@link net.minecraft.client.gui.components.ChatComponent} internals.
 */
public interface ChatComponentAccess {

    /**
     * Returns the live list of stored chat messages, newest first.
     *
     * @return the mutable message list
     */
    List<GuiMessage> alumite$getAllMessages();

    void alumite$refreshTrimmedMessages();

    /**
     * Hides stored messages that fail the filter from the visible chat, and re-wraps the visible lines.
     *
     * @param messageFilter the predicate a message must pass to stay visible, or null to show every message
     */
    void alumite$setVisibleMessageFilter(Predicate<GuiMessage> messageFilter);

    /**
     * Removes the newest stored message and re-wraps the visible chat lines.
     */
    void alumite$removeNewestMessage();

    /**
     * Adds a message to chat without running the chat module transforms or history recording.
     *
     * @param contents the message to add
     */
    void alumite$addDirect(Component contents);
}

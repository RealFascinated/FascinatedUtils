package cc.fascinated.fascinatedutils.mixininterface.gui;

import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.network.chat.Component;

import java.util.List;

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

    /**
     * Removes the newest stored message and its wrapped lines from the visible chat, without re-wrapping older messages.
     */
    void alumite$removeNewestMessage();

    /**
     * Swaps the stored message whose content is the original for one with the replacement content, at the same position,
     * and re-wraps the visible lines.
     *
     * @param original    the content of the stored message to replace
     * @param replacement the content to store in its place
     * @return whether a stored message was found and replaced
     */
    boolean alumite$replaceMessage(Component original, Component replacement);

    /**
     * Adds a message to chat without running the chat module transforms or history recording.
     *
     * @param contents the message to add
     */
    void alumite$addDirect(Component contents);
}

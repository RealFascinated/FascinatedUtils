package cc.fascinated.fascinatedutils.mixin.chatsource.chat;

import cc.fascinated.fascinatedutils.mixininterface.gui.ChatComponentAccess;
import cc.fascinated.fascinatedutils.systems.chat.ChatMessageHooks;
import net.minecraft.client.GuiMessage;
import net.minecraft.client.GuiMessageTag;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MessageSignature;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.function.Predicate;

/**
 * Filters, transforms and stores chat lines on 1.21.11, where the message entry point takes no source argument.
 */
@Mixin(ChatComponent.class)
public abstract class ChatComponentMixin implements ChatComponentAccess {

    @Shadow
    @Final
    private List<GuiMessage> allMessages;

    @Shadow
    @Final
    private List<GuiMessage.Line> trimmedMessages;

    @Shadow
    private int chatScrollbarPos;

    @Unique
    private final ChatMessageHooks alumite$chatMessageHooks = new ChatMessageHooks();

    @Unique
    private Predicate<GuiMessage> alumite$visibleMessageFilter;

    @Shadow
    protected abstract void refreshTrimmedMessages();

    @Shadow
    public abstract void scrollChat(int posInc);

    @Shadow
    protected abstract void addMessage(Component contents, @Nullable MessageSignature signature, @Nullable GuiMessageTag tag);

    @Inject(method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/GuiMessageTag;)V", at = @At("HEAD"), cancellable = true)
    private void alumite$onAddMessage(Component contents, @Nullable MessageSignature signature, @Nullable GuiMessageTag tag, CallbackInfo ci) {
        ChatMessageHooks.AddMessageOutcome outcome = alumite$chatMessageHooks.beforeAddMessage(contents);
        if (outcome == ChatMessageHooks.AddMessageOutcome.CANCEL) {
            ci.cancel();
            return;
        }
        if (outcome == ChatMessageHooks.AddMessageOutcome.REPLACE) {
            try {
                addMessage(alumite$chatMessageHooks.replacementContents(), signature, tag);
            } finally {
                alumite$chatMessageHooks.endReplacement();
            }
            ci.cancel();
        }
    }

    @Inject(method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/GuiMessageTag;)V", at = @At("RETURN"))
    private void alumite$afterAddMessage(Component contents, @Nullable MessageSignature signature, @Nullable GuiMessageTag tag, CallbackInfo ci) {
        if (alumite$chatMessageHooks.afterAddMessage()) {
            refreshTrimmedMessages();
        }
    }

    @Override
    public List<GuiMessage> alumite$getAllMessages() {
        return allMessages;
    }

    @Override
    public void alumite$setVisibleMessageFilter(Predicate<GuiMessage> messageFilter) {
        alumite$visibleMessageFilter = messageFilter;
        refreshTrimmedMessages();
    }

    @Override
    public boolean alumite$replaceMessage(Component original, Component replacement) {
        for (int i = 0; i < allMessages.size(); i++) {
            GuiMessage message = allMessages.get(i);
            if (message.content() == original) {
                allMessages.set(i, new GuiMessage(message.addedTime(), replacement, message.signature(), message.tag()));
                // Re-wrapping calls scrollChat for every re-added row while scrolled, which would jump the view, so the position is restored afterwards.
                int savedScrollbarPos = chatScrollbarPos;
                chatScrollbarPos = 0;
                refreshTrimmedMessages();
                scrollChat(savedScrollbarPos);
                return true;
            }
        }
        return false;
    }

    @Override
    public void alumite$removeNewestMessage() {
        allMessages.removeFirst();
        // 1.21.11 wrapped lines do not reference their message, so the visible lines are re-wrapped instead.
        refreshTrimmedMessages();
    }

    /**
     * Drops a message from the visible lines while a chat search filter is active and the message does not match.
     *
     * @param message    the stored message being wrapped into visible lines
     * @param callbackInfo the callback info used to skip wrapping the message
     */
    @Inject(method = "addMessageToDisplayQueue", at = @At("HEAD"), cancellable = true)
    private void alumite$skipFilteredMessage(GuiMessage message, CallbackInfo callbackInfo) {
        if (alumite$visibleMessageFilter != null && !alumite$visibleMessageFilter.test(message)) {
            callbackInfo.cancel();
        }
    }

    @Override
    public void alumite$addDirect(Component contents) {
        addMessage(contents, null, null);
    }
}

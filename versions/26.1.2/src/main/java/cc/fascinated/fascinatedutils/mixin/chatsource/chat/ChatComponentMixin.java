package cc.fascinated.fascinatedutils.mixin.chatsource.chat;

import cc.fascinated.fascinatedutils.mixininterface.gui.ChatComponentAccess;
import cc.fascinated.fascinatedutils.systems.chat.ChatMessageHooks;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.multiplayer.chat.GuiMessageSource;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MessageSignature;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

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

    @Shadow
    protected abstract void refreshTrimmedMessages();

    @Shadow
    public abstract void scrollChat(int posInc);

    @Shadow
    protected abstract void addMessage(Component contents, @Nullable MessageSignature signature, GuiMessageSource source, @Nullable GuiMessageTag tag);

    @Inject(method = "addMessage", at = @At("HEAD"), cancellable = true)
    private void alumite$onAddMessage(Component contents, @Nullable MessageSignature signature, GuiMessageSource source, @Nullable GuiMessageTag tag, CallbackInfo ci) {
        ChatMessageHooks.AddMessageOutcome outcome = alumite$chatMessageHooks.beforeAddMessage(contents);
        if (outcome == ChatMessageHooks.AddMessageOutcome.CANCEL) {
            ci.cancel();
            return;
        }
        if (outcome == ChatMessageHooks.AddMessageOutcome.REPLACE) {
            try {
                addMessage(alumite$chatMessageHooks.replacementContents(), signature, source, tag);
            } finally {
                alumite$chatMessageHooks.endReplacement();
            }
            ci.cancel();
        }
    }

    @Inject(method = "addMessage", at = @At("RETURN"))
    private void alumite$afterAddMessage(Component contents, @Nullable MessageSignature signature, GuiMessageSource source, @Nullable GuiMessageTag tag, CallbackInfo ci) {
        if (alumite$chatMessageHooks.afterAddMessage()) {
            refreshTrimmedMessages();
        }
    }

    @Override
    public List<GuiMessage> alumite$getAllMessages() {
        return allMessages;
    }

    @Override
    public void alumite$removeNewestMessage() {
        GuiMessage newest = allMessages.removeFirst();
        // The newest message's wrapped lines sit at the front, so only those are dropped instead of re-wrapping the whole chat.
        while (!trimmedMessages.isEmpty() && trimmedMessages.getFirst().parent() == newest) {
            trimmedMessages.removeFirst();
        }
    }

    @Override
    public boolean alumite$replaceMessage(Component original, Component replacement) {
        for (int i = 0; i < allMessages.size(); i++) {
            GuiMessage message = allMessages.get(i);
            if (message.content() == original) {
                allMessages.set(i, new GuiMessage(message.addedTime(), replacement, message.signature(), message.source(), message.tag()));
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
    public void alumite$addDirect(Component contents) {
        addMessage(contents, null, GuiMessageSource.SYSTEM_CLIENT, null);
    }
}

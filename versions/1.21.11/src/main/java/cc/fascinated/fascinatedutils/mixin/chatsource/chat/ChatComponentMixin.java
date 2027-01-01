package cc.fascinated.fascinatedutils.mixin.chatsource.chat;

import cc.fascinated.fascinatedutils.event.FascinatedEventBus;
import cc.fascinated.fascinatedutils.event.impl.chat.ChatMessageEvent;
import cc.fascinated.fascinatedutils.mixininterface.gui.ChatComponentAccess;
import cc.fascinated.fascinatedutils.platform.gui.text.MinecraftTextLine;
import cc.fascinated.fascinatedutils.platform.gui.text.TextLine;
import cc.fascinated.fascinatedutils.systems.chat.ChatHistory;
import cc.fascinated.fascinatedutils.systems.chat.ChatSearch;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.chat.ChatModule;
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
import java.util.Optional;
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

    @Unique
    private boolean alumite$reentry;

    @Unique
    private Predicate<GuiMessage> alumite$visibleMessageFilter;

    @Shadow
    protected abstract void refreshTrimmedMessages();

    @Shadow
    protected abstract void addMessage(Component contents, @Nullable MessageSignature signature, @Nullable GuiMessageTag tag);

    @Inject(method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/GuiMessageTag;)V", at = @At("HEAD"), cancellable = true)
    private void alumite$onAddMessage(Component contents, @Nullable MessageSignature signature, @Nullable GuiMessageTag tag, CallbackInfo ci) {
        ChatHistory chatHistory = ModuleRegistry.INSTANCE.getModule(ChatModule.class).orElseThrow().getHistory();
        if (alumite$reentry || chatHistory.isReplaying()) {
            ChatSearch.INSTANCE.setAddingMessage(true);
            return;
        }

        chatHistory.replayIfNewConnection();

        TextLine original = new MinecraftTextLine(contents);
        ChatMessageEvent event = new ChatMessageEvent(original);
        FascinatedEventBus.INSTANCE.postCancellable(event);
        if (event.isCancelled()) {
            ci.cancel();
            return;
        }

        Optional<ChatModule> moduleOptional = ModuleRegistry.INSTANCE.getModule(ChatModule.class);
        if (moduleOptional.isPresent() && moduleOptional.get().isEnabled()) {
            TextLine transformed = moduleOptional.get().transform(original);
            if (transformed != original) {
                alumite$reentry = true;
                try {
                    addMessage(((MinecraftTextLine) transformed).getContents(), signature, tag);
                } finally {
                    alumite$reentry = false;
                }
                ci.cancel();
                return;
            }
        }
        ChatSearch.INSTANCE.setAddingMessage(true);
    }

    @Inject(method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/GuiMessageTag;)V", at = @At("RETURN"))
    private void alumite$afterAddMessage(Component contents, @Nullable MessageSignature signature, @Nullable GuiMessageTag tag, CallbackInfo ci) {
        ChatSearch.INSTANCE.setAddingMessage(false);
        if (ChatSearch.INSTANCE.isActive()) {
            refreshTrimmedMessages();
        }
    }

    @Override
    public List<GuiMessage> alumite$getAllMessages() {
        return allMessages;
    }

    @Override
    public void alumite$refreshTrimmedMessages() {
        refreshTrimmedMessages();
    }

    @Override
    public void alumite$setVisibleMessageFilter(Predicate<GuiMessage> messageFilter) {
        alumite$visibleMessageFilter = messageFilter;
        refreshTrimmedMessages();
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

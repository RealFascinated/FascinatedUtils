package cc.fascinated.fascinatedutils.mixin.chatsource.chat;

import cc.fascinated.fascinatedutils.debug.perf.core.PerfProbe;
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

    @Unique
    private static final PerfProbe.Section ALUMITE$ADD_MESSAGE = PerfProbe.INSTANCE.section("chat.add_message");

    @Unique
    private final ChatMessageHooks alumite$chatMessageHooks = new ChatMessageHooks();

    @Shadow
    protected abstract void refreshTrimmedMessages();

    @Shadow
    protected abstract void addMessage(Component contents, @Nullable MessageSignature signature, GuiMessageSource source, @Nullable GuiMessageTag tag);

    @Inject(method = "addMessage", at = @At("HEAD"), cancellable = true)
    private void alumite$onAddMessage(Component contents, @Nullable MessageSignature signature, GuiMessageSource source, @Nullable GuiMessageTag tag, CallbackInfo ci) {
        long start = ALUMITE$ADD_MESSAGE.begin();
        try {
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
        } finally {
            ALUMITE$ADD_MESSAGE.end(start);
        }
    }

    @Inject(method = "addMessage", at = @At("RETURN"))
    private void alumite$afterAddMessage(Component contents, @Nullable MessageSignature signature, GuiMessageSource source, @Nullable GuiMessageTag tag, CallbackInfo ci) {
        long start = ALUMITE$ADD_MESSAGE.begin();
        try {
            if (alumite$chatMessageHooks.afterAddMessage()) {
                refreshTrimmedMessages();
            }
        } finally {
            ALUMITE$ADD_MESSAGE.end(start);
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
    public void alumite$removeNewestMessage() {
        GuiMessage newest = allMessages.removeFirst();
        // The newest message's wrapped lines sit at the front, so only those are dropped instead of re-wrapping the whole chat.
        while (!trimmedMessages.isEmpty() && trimmedMessages.getFirst().parent() == newest) {
            trimmedMessages.removeFirst();
        }
    }

    @Override
    public void alumite$addDirect(Component contents) {
        addMessage(contents, null, GuiMessageSource.SYSTEM_CLIENT, null);
    }
}

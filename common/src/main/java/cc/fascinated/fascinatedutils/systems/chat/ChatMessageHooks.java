package cc.fascinated.fascinatedutils.systems.chat;

import cc.fascinated.fascinatedutils.event.FascinatedEventBus;
import cc.fascinated.fascinatedutils.event.impl.chat.ChatMessageEvent;
import cc.fascinated.fascinatedutils.platform.gui.text.AdventureText;
import cc.fascinated.fascinatedutils.platform.gui.text.MinecraftTextLine;
import cc.fascinated.fascinatedutils.platform.gui.text.TextLine;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.chat.ChatModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.translation.TranslationModule;
import net.minecraft.network.chat.Component;

import java.util.Optional;

/**
 * Filters and transforms each chat message before the chat stores it. The chat component mixins only hook the add call and
 * delegate here, so the rules are written once for every game version. One instance belongs to each chat component, because
 * it tracks whether the chat is re-adding a message it transformed.
 */
public class ChatMessageHooks {
    private boolean replacing;
    private Component replacementContents;

    /**
     * Decides what happens to a message the chat is about to add. A message is replaced when a chat module transforms it,
     * which re-enters the add call with the replacement while {@link #replacing} is set.
     *
     * @param contents the message the chat is about to add
     * @return what the chat must do with the message
     */
    public AddMessageOutcome beforeAddMessage(Component contents) {
        ChatHistory chatHistory = ModuleRegistry.INSTANCE.getModule(ChatModule.class).orElseThrow().getHistory();
        if (replacing || chatHistory.isReplaying()) {
            ChatSearch.INSTANCE.setAddingMessage(true);
            return AddMessageOutcome.KEEP;
        }

        chatHistory.replayIfNewConnection();

        TextLine original = new MinecraftTextLine(contents);
        ChatMessageEvent event = new ChatMessageEvent(original);
        FascinatedEventBus.INSTANCE.postCancellable(event);
        if (event.isCancelled()) {
            return AddMessageOutcome.CANCEL;
        }

        TextLine shown = original;
        Optional<ChatModule> moduleOptional = ModuleRegistry.INSTANCE.getModule(ChatModule.class);
        if (moduleOptional.isPresent() && moduleOptional.get().isEnabled()) {
            TextLine transformed = moduleOptional.get().transform(original);
            if (transformed != original) {
                replacing = true;
                replacementContents = ((MinecraftTextLine) transformed).getContents();
                shown = transformed;
            }
        }
        // Translated after the chat module so the line that is stored is the one that gets replaced. The translation gets the
        // text with its formatting codes turned into styles, so the codes are never sent.
        Optional<TranslationModule> translationModuleOptional = ModuleRegistry.INSTANCE.getModule(TranslationModule.class);
        if (translationModuleOptional.isPresent()) {
            TextLine styledOriginal = AdventureText.expandLegacyCodes(original);
            translationModuleOptional.get().translateChatLine(styledOriginal, shown, moduleOptional.orElseThrow());
        }
        if (replacing) {
            return AddMessageOutcome.REPLACE;
        }
        ChatSearch.INSTANCE.setAddingMessage(true);
        return AddMessageOutcome.KEEP;
    }

    /**
     * Returns the transformed message to add in place of the original after {@link AddMessageOutcome#REPLACE}.
     *
     * @return the replacement message contents
     */
    public Component replacementContents() {
        return replacementContents;
    }

    /**
     * Clears the re-entry state once the replacement message has been added. Must run even when adding fails.
     */
    public void endReplacement() {
        replacing = false;
        replacementContents = null;
    }

    /**
     * Ends the add call's bookkeeping after the message is stored.
     *
     * @return true when a chat search is active and the visible lines must be re-wrapped
     */
    public boolean afterAddMessage() {
        ChatSearch.INSTANCE.setAddingMessage(false);
        return ChatSearch.INSTANCE.isActive();
    }

    /**
     * What the chat must do with a message it is about to add.
     */
    public enum AddMessageOutcome {
        /** The message is stored as it arrived. */
        KEEP,
        /** The message is dropped. */
        CANCEL,
        /** The message is dropped and the replacement from {@link #replacementContents()} is added instead. */
        REPLACE
    }
}

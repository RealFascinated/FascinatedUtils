package cc.fascinated.fascinatedutils.systems.modules.impl.translation;

import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.common.setting.impl.BooleanSetting;
import cc.fascinated.fascinatedutils.common.setting.impl.EnumSetting;
import cc.fascinated.fascinatedutils.event.impl.ClientTickEvent;
import cc.fascinated.fascinatedutils.platform.client.chat.ChatDecorator;
import cc.fascinated.fascinatedutils.platform.client.chat.ChatLog;
import cc.fascinated.fascinatedutils.platform.client.view.ClientView;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.platform.gui.text.TextLine;
import cc.fascinated.fascinatedutils.systems.chat.SenderPrefix;
import cc.fascinated.fascinatedutils.systems.chat.translate.ChatTranslator;
import cc.fascinated.fascinatedutils.systems.chat.translate.SpacedRuns;
import cc.fascinated.fascinatedutils.systems.chat.translate.TranslationLanguage;
import cc.fascinated.fascinatedutils.systems.chat.translate.TranslationPriority;
import cc.fascinated.fascinatedutils.systems.chat.translate.TranslationResult;
import cc.fascinated.fascinatedutils.systems.modules.Module;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.chat.ChatModule;
import cc.fascinated.fascinatedutils.systems.modules.impl.translation.line.LineTranslator;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleCategory;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleId;
import lombok.AccessLevel;
import lombok.Getter;
import meteordevelopment.orbit.EventHandler;
import net.kyori.adventure.text.Component;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Settings for translating messages written in other languages into the user's language. Translation is enabled by
 * default, and the user can turn it off because the messages are sent to an external server.
 */
@Getter
public class TranslationModule extends Module {
    /**
     * Section header that groups the chat translation settings.
     */
    private static final String CHAT_CATEGORY_DISPLAY_KEY = "alumite.setting.category.chat";
    /**
     * Section header that groups the tab list translation settings.
     */
    private static final String TAB_LIST_CATEGORY_DISPLAY_KEY = "alumite.setting.category.tab_list";
    /**
     * Section header that groups the disconnect screen translation settings.
     */
    private static final String DISCONNECT_SCREEN_CATEGORY_DISPLAY_KEY = "alumite.setting.category.disconnect_screen";
    /**
     * Section header that groups the server list translation settings.
     */
    private static final String SERVER_LIST_CATEGORY_DISPLAY_KEY = "alumite.setting.category.server_list";
    /**
     * How many of the newest shown chat lines are kept, so turning chat translation on translates the ones already in chat.
     */
    private static final int RECENT_CHAT_LINE_LIMIT = 50;

    private final EnumSetting<TranslationLanguage> targetLanguage = EnumSetting.<TranslationLanguage>builder().id("target_language").defaultValue(TranslationLanguage.ENGLISH).dropdown(true).build();
    private final BooleanSetting chat = BooleanSetting.builder().id("chat").defaultValue(true).categoryDisplayKey(CHAT_CATEGORY_DISPLAY_KEY).build();
    private final BooleanSetting showTranslatedTag = BooleanSetting.builder().id("show_translated_tag").defaultValue(true).categoryDisplayKey(CHAT_CATEGORY_DISPLAY_KEY).build();
    private final BooleanSetting tabList = BooleanSetting.builder().id("tab_list").defaultValue(true).categoryDisplayKey(TAB_LIST_CATEGORY_DISPLAY_KEY).build();
    private final BooleanSetting disconnectScreen = BooleanSetting.builder().id("disconnect_screen").defaultValue(true).categoryDisplayKey(DISCONNECT_SCREEN_CATEGORY_DISPLAY_KEY).build();
    private final BooleanSetting serverList = BooleanSetting.builder().id("server_list").defaultValue(true).categoryDisplayKey(SERVER_LIST_CATEGORY_DISPLAY_KEY).build();

    private final ChatTranslator chatTranslator = new ChatTranslator();
    private final SpacedRuns spacedRuns = new SpacedRuns();
    @Getter(AccessLevel.NONE)
    private final ChatLog chatLog;
    @Getter(AccessLevel.NONE)
    private final ChatDecorator chatDecorator;
    @Getter(AccessLevel.NONE)
    private final ClientView clientView;
    @Getter(AccessLevel.NONE)
    private final PendingLineReplacements pendingReplacements = new PendingLineReplacements();
    @Getter(AccessLevel.NONE)
    private final TextSurface tabListSurface = new TextSurface(tabList);
    @Getter(AccessLevel.NONE)
    private final TextSurface disconnectScreenSurface = new TextSurface(disconnectScreen);
    @Getter(AccessLevel.NONE)
    private final TextSurface serverListSurface = new TextSurface(serverList);
    /**
     * The newest shown chat lines, oldest first, kept so a line shown while translation was off can be translated later.
     */
    @Getter(AccessLevel.NONE)
    private final Deque<RecentChatLine> recentChatLines = new ArrayDeque<>();
    @Getter(AccessLevel.NONE)
    private final ChatBackfill chatBackfill = new ChatBackfill(pendingReplacements);
    /**
     * The connection the chat lines were last kept for. A new connection drops the lines of the previous server.
     */
    @Getter(AccessLevel.NONE)
    private int appliedConnectionGeneration;
    /**
     * The chat settings the backfill was last started or stopped for, so a change restarts or stops it on the next tick.
     */
    @Getter(AccessLevel.NONE)
    private @Nullable ChatSettings appliedChatSettings;

    /**
     * Creates the translation module, enabled by default.
     *
     * @param translator    the active translations for the UI
     * @param chatLog       the visible chat, where translated lines replace the original lines
     * @param chatDecorator builds the translated chat line with its marker and hover text
     * @param clientView    reports the connection, so the chat lines of a previous server are dropped when a new one is joined
     */
    public TranslationModule(Translator translator, ChatLog chatLog, ChatDecorator chatDecorator, ClientView clientView) {
        super(translator, ModuleId.TRANSLATION, ModUiTextures.MESSAGE_CIRCLE, ModuleCategory.GENERAL, true);
        this.chatLog = chatLog;
        this.chatDecorator = chatDecorator;
        this.clientView = clientView;
        addSetting(targetLanguage);
        addSetting(chat);
        addSetting(showTranslatedTag);
        addSetting(tabList);
        addSetting(disconnectScreen);
        addSetting(serverList);
    }

    /**
     * Translates the lines of the tab list header or footer. Returns the same instance when no line changes, so the caller can
     * keep the vanilla component.
     *
     * @param original the header or footer as an Adventure component
     * @return the component to show, which is the original when tab list translation is off
     */
    public Component translateTabList(Component original) {
        return tabListSurface.translate(original);
    }

    /**
     * Translates the reason shown on the disconnect screen. Returns the same instance when no line changes, so the caller can
     * keep the vanilla component. Components that are already localised by the game are returned as they are.
     *
     * @param original the disconnect reason as an Adventure component
     * @return the component to show, which is the original when disconnect screen translation is off
     */
    public Component translateDisconnectScreen(Component original) {
        return disconnectScreenSurface.translate(original);
    }

    /**
     * Translates the description of a server in the server list, which is drawn again every frame, so a translation that arrives
     * shows up on the next frame. The legacy formatting codes are already turned into styles by the caller, so the translation
     * never receives them and the colours survive. The server's stored description is not changed.
     *
     * @param original the server's description as the ping stored it, with its legacy formatting codes turned into styles
     * @return the description to draw, which is the original when server list translation is off
     */
    public Component translateServerMotd(Component original) {
        return serverListSurface.translate(original);
    }

    /**
     * Sets the action that shows the disconnect screen again with its reason, run when a translation arrives or a setting changes.
     *
     * @param refresher the action that re-lays out the disconnect screen
     */
    public void setDisconnectScreenRefresher(Runnable refresher) {
        disconnectScreenSurface.translator.setRefresher(refresher);
    }

    /**
     * Sets the action that shows the tab list header and footer again, run when a translation arrives or a setting changes.
     *
     * @param refresher the action that sets the header and footer again
     */
    public void setTabListRefresher(Runnable refresher) {
        tabListSurface.translator.setRefresher(refresher);
    }

    /**
     * Records a chat message that was just shown and translates it when chat translation is on. The translation is requested
     * in the background, so the original stays visible until then. The replacement keeps the decorations the shown line had,
     * such as its original timestamp, so they are captured now rather than when the translation arrives. The swap waits for
     * the next client tick even when the translation is already known, because the chat call that shows the line has not
     * stored it yet. Lines shown while translation is off are translated later, when it is turned on.
     *
     * @param original   the message as the game sent it, whose text is translated
     * @param shown      the message the chat stored, which is the line that gets replaced
     * @param chatModule the chat module that showed the message, which supplies the decorations and the saved history
     */
    public void translateChatLine(TextLine original, TextLine shown, ChatModule chatModule) {
        int prefixLength = SenderPrefix.of(original.plain()).getLength();
        RecentChatLine recentLine = RecentChatLine.of(original, shown, chatModule.getLastDecoration(), prefixLength, chatDecorator.bodyRuns(original, prefixLength));
        recentChatLines.addLast(recentLine);
        if (recentChatLines.size() > RECENT_CHAT_LINE_LIMIT) {
            recentChatLines.removeFirst();
        }
        if (!isEnabled() || !chat.isEnabled()) {
            return;
        }
        recentLine.claimTranslation();
        pendingReplacements.schedule(translateBody(recentLine.getBodyRuns(), targetLanguage.getValue(), TranslationPriority.LIVE), (result) -> {
            switch (result) {
                case TranslationResult.Translated translated -> applyTranslation(recentLine, chatModule, translated);
                case TranslationResult.Untranslated untranslated -> {
                }
                case TranslationResult.Failed failed -> recentLine.releaseTranslation();
            }
        });
    }

    /**
     * Applies queued line swaps once per client tick. Ticks run after the chat call that queued them has returned. Also starts
     * or stops the chat backfill when the chat settings change, drops the chat lines of a previous connection, and sends the
     * backfill's next paced requests.
     *
     * @param event the client tick that drains the queue
     */
    @EventHandler
    private void onClientTick(ClientTickEvent event) {
        pendingReplacements.drain();
        int connectionGeneration = clientView.connectionGeneration();
        if (connectionGeneration != appliedConnectionGeneration) {
            appliedConnectionGeneration = connectionGeneration;
            // Lines shown by the previous connection belong to its server, so they are never translated or sent again.
            recentChatLines.clear();
            chatBackfill.stop();
        }
        ChatSettings currentChatSettings = new ChatSettings(isEnabled() && chat.isEnabled(), targetLanguage.getValue());
        if (!currentChatSettings.equals(appliedChatSettings)) {
            appliedChatSettings = currentChatSettings;
            if (currentChatSettings.translationEnabled()) {
                startChatBackfill();
            } else {
                chatBackfill.stop();
            }
        }
        chatBackfill.pump();
        tabListSurface.applySettingsChange();
        disconnectScreenSurface.applySettingsChange();
        serverListSurface.applySettingsChange();
    }

    /**
     * A vanilla text surface translated line by line, such as the tab list or the server list. It keeps the translator that
     * remembers the surface's translations and the settings they were made with, so a change to those settings forgets the
     * memo and refreshes the surface on the next tick.
     */
    private class TextSurface {
        private final BooleanSetting setting;
        private final LineTranslator translator = new LineTranslator(chatTranslator, pendingReplacements);
        /**
         * The settings the surface was last translated with, so a change can refresh it on the next tick.
         */
        private @Nullable TextTranslationSettings appliedSettings;

        /**
         * Creates the surface of one translation setting.
         *
         * @param setting the setting that turns translation of the surface on or off
         */
        private TextSurface(BooleanSetting setting) {
            this.setting = setting;
        }

        /**
         * Translates the lines of a component with this surface's translator, or returns the original when translation is off.
         *
         * @param original the text as the game sent it
         * @return the translated component, or the original when it is off or no line changed
         */
        private Component translate(Component original) {
            if (!isEnabled() || !setting.isEnabled()) {
                return original;
            }
            return translator.translate(original, targetLanguage.getValue());
        }

        /**
         * Forgets the memo and refreshes the surface when its settings changed since the last tick.
         */
        private void applySettingsChange() {
            TextTranslationSettings currentSettings = new TextTranslationSettings(isEnabled() && setting.isEnabled(), targetLanguage.getValue());
            if (currentSettings.equals(appliedSettings)) {
                return;
            }
            appliedSettings = currentSettings;
            // Drops the memo first, so the refresh sends the text back through the new language or the off switch.
            translator.clear();
            translator.refresh();
        }
    }

    /**
     * The settings that decide how a text surface, such as the tab list or the disconnect screen, is translated. A change to
     * any of them forgets the memo and refreshes the surface.
     *
     * @param translationEnabled whether translation is on, which needs the module and the surface's Translate setting enabled
     * @param targetLanguage     the language the text is translated into
     */
    private record TextTranslationSettings(boolean translationEnabled, TranslationLanguage targetLanguage) {
    }

    /**
     * The settings that decide whether shown chat lines are translated. A change to either one stops the backfill, and
     * restarts it for the lines not yet translated when translation is still on.
     *
     * @param translationEnabled whether chat translation is on, which needs the module and the Translate setting enabled
     * @param targetLanguage     the language chat lines are translated into
     */
    private record ChatSettings(boolean translationEnabled, TranslationLanguage targetLanguage) {
    }

    /**
     * Queues every shown chat line that has not been sent for translation yet, newest first, and starts the backfill on them.
     */
    private void startChatBackfill() {
        ChatModule chatModule = ModuleRegistry.INSTANCE.getModule(ChatModule.class).orElseThrow();
        TranslationLanguage target = targetLanguage.getValue();
        List<RecentChatLine> untranslatedLines = new ArrayList<>();
        for (Iterator<RecentChatLine> newestFirst = recentChatLines.descendingIterator(); newestFirst.hasNext(); ) {
            RecentChatLine recentLine = newestFirst.next();
            if (!recentLine.isTranslationClaimed()) {
                untranslatedLines.add(recentLine);
            }
        }
        chatBackfill.start(untranslatedLines, (bodyRuns) -> translateBody(bodyRuns, target, TranslationPriority.BACKFILL), (recentLine, translated) ->
                applyTranslation(recentLine, chatModule, translated));
    }

    /**
     * Sends the body of a chat line to the translator. A body with one run is sent as plain text, and a body with several runs
     * is sent as HTML so each run keeps its own style.
     *
     * @param bodyRuns the text after the sender prefix, split into runs of one style each
     * @param target   the language the body is translated into
     * @param priority the queue the request waits in when the request limit is reached
     * @return the future of the translation, whose text is HTML when the body has several runs
     */
    private CompletableFuture<TranslationResult> translateBody(List<String> bodyRuns, TranslationLanguage target, TranslationPriority priority) {
        if (bodyRuns.size() > 1) {
            return chatTranslator.translateHtmlRuns(spacedRuns.sentTexts(bodyRuns), target, priority);
        }
        return chatTranslator.translate(String.join("", bodyRuns), target, priority);
    }

    /**
     * Swaps the shown line for its translated form. Does nothing when the line is no longer shown, or when the reply lost the
     * runs of the body, so the line keeps its original text. Runs on the client tick.
     *
     * @param recentLine the shown line, with the decorations it had and the prefix kept untranslated
     * @param chatModule the chat module whose saved history and stacking state follow the replacement
     * @param translated the translation of the text after the prefix, which is HTML when the body has several runs, with the
     *                   language the server detected it as
     */
    private void applyTranslation(RecentChatLine recentLine, ChatModule chatModule, TranslationResult.Translated translated) {
        Optional<List<String>> translatedRuns = recentLine.translatedRuns(translated.text());
        if (translatedRuns.isEmpty()) {
            return;
        }
        String sourceLanguage = targetLanguage.getValue().nameOf(translated.sourceCode()).orElse(null);
        TextLine translatedLine = chatDecorator.translated(recentLine.getOriginal(), recentLine.getPrefixLength(), translatedRuns.get(), showTranslatedTag.isEnabled(), sourceLanguage);
        TextLine replacement = chatModule.decorate(translatedLine, recentLine.getDecoration());
        TextLine shown = recentLine.getShown();
        if (chatLog.replaceLine(shown, replacement)) {
            chatModule.getHistory().replaceLine(shown, replacement);
            chatModule.replaceShownMessage(shown, replacement);
        }
    }
}

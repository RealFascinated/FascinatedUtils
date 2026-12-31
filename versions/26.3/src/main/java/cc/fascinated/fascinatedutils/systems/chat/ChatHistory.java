package cc.fascinated.fascinatedutils.systems.chat;

import cc.fascinated.fascinatedutils.platform.chat.MinecraftChatHistoryText;
import cc.fascinated.fascinatedutils.platform.chat.MinecraftChatLog;
import cc.fascinated.fascinatedutils.platform.client.ChatLog;
import cc.fascinated.fascinatedutils.platform.client.ClientView;
import cc.fascinated.fascinatedutils.platform.client.MinecraftClientView;
import cc.fascinated.fascinatedutils.platform.gui.TextLine;
import cc.fascinated.fascinatedutils.event.FascinatedEventBus;
import cc.fascinated.fascinatedutils.event.impl.ClientTickEvent;
import cc.fascinated.fascinatedutils.event.impl.lifecycle.ClientStoppingEvent;
import cc.fascinated.fascinatedutils.systems.config.io.AtomicFiles;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.chat.ChatModule;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import meteordevelopment.orbit.EventHandler;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Slf4j
public class ChatHistory {
    public static ChatHistory INSTANCE;

    private static final ClientView CLIENT_VIEW = new MinecraftClientView();
    private static final ChatLog CHAT_LOG = new MinecraftChatLog();

    private final Path historyPath;

    private static final int MAX_ENTRIES = 100;
    private static final int FLUSH_INTERVAL_TICKS = 200;

    private final List<TextLine> entries = new ArrayList<>();
    private final List<String> unparsedLines = new ArrayList<>();
    private int lastConnectionGeneration;
    private boolean dirty;
    private int ticksSinceFlush;

    /**
     * True while saved messages are being re-added to chat, so they are not transformed or recorded again.
     */
    @Getter
    private boolean replaying;

    public ChatHistory(Path dataDirectory) {
        historyPath = dataDirectory.resolve("chat_history.jsonl");
        load();
        FascinatedEventBus.INSTANCE.subscribe(this);
        INSTANCE = this;
    }

    /**
     * Records a finished chat message so it can be restored in a later session.
     *
     * @param message the message exactly as it was shown in chat
     */
    public void record(TextLine message) {
        entries.add(message);
        trim();
        dirty = true;
    }

    /**
     * Replaces the most recently recorded message, used when a duplicate is stacked.
     *
     * @param message the updated message
     */
    public void replaceLast(TextLine message) {
        if (entries.isEmpty()) {
            record(message);
            return;
        }
        entries.set(entries.size() - 1, message);
        dirty = true;
    }

    @EventHandler
    private void onClientTick(ClientTickEvent event) {
        replayIfNewConnection();
        if (dirty && ++ticksSinceFlush >= FLUSH_INTERVAL_TICKS) {
            save();
        }
    }

    /**
     * Restores saved messages the first time it is called for a new server connection, so they appear before any message the server sends.
     */
    public void replayIfNewConnection() {
        int connectionGeneration = CLIENT_VIEW.connectionGeneration();
        if (connectionGeneration == lastConnectionGeneration) {
            return;
        }
        lastConnectionGeneration = connectionGeneration;
        if (connectionGeneration != 0) {
            replay();
        }
    }

    @EventHandler
    private void onClientStopping(ClientStoppingEvent event) {
        save();
    }

    private void replay() {
        Optional<ChatModule> moduleOptional = ModuleRegistry.INSTANCE.getModule(ChatModule.class);
        if (moduleOptional.isEmpty() || !moduleOptional.get().isEnabled() || !moduleOptional.get().getSaveHistory().isEnabled() || entries.isEmpty()) {
            return;
        }
        List<TextLine> snapshot = List.copyOf(entries);
        replaying = true;
        try {
            for (TextLine entry : snapshot) {
                CHAT_LOG.addDirect(entry);
            }
            CHAT_LOG.addSessionMarker();
        } finally {
            replaying = false;
        }
    }

    private void trim() {
        while (entries.size() > MAX_ENTRIES) {
            entries.removeFirst();
        }
    }

    private void save() {
        dirty = false;
        ticksSinceFlush = 0;
        StringBuilder content = new StringBuilder();
        for (TextLine entry : entries) {
            MinecraftChatHistoryText.encode(entry).ifPresent(json -> content.append(json).append(System.lineSeparator()));
        }
        for (String unparsedLine : unparsedLines) {
            content.append(unparsedLine).append(System.lineSeparator());
        }
        try {
            AtomicFiles.INSTANCE.writeAtomically(historyPath, content.toString());
        } catch (IOException exception) {
            log.warn("Failed to save chat history: {}", exception.toString());
        }
    }

    private void load() {
        Path path = historyPath;
        if (!Files.exists(path)) {
            return;
        }
        try {
            for (String line : Files.readAllLines(path, StandardCharsets.UTF_8)) {
                if (line.isBlank()) {
                    continue;
                }
                try {
                    JsonElement json = JsonParser.parseString(line);
                    MinecraftChatHistoryText.decode(json).ifPresentOrElse(entries::add, () -> unparsedLines.add(line));
                } catch (RuntimeException exception) {
                    // Kept and written back on save so one bad line neither aborts the load nor erases the rest of the history.
                    unparsedLines.add(line);
                    log.warn("Skipping unreadable chat history line: {}", exception.toString());
                }
            }
            trim();
        } catch (IOException exception) {
            log.warn("Failed to load chat history: {}", exception.toString());
        }
    }
}

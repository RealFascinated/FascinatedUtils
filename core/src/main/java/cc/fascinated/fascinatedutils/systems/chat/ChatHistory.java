package cc.fascinated.fascinatedutils.systems.chat;

import cc.fascinated.fascinatedutils.platform.client.chat.ChatLog;
import cc.fascinated.fascinatedutils.platform.client.view.ClientView;
import cc.fascinated.fascinatedutils.platform.gui.text.TextLine;
import cc.fascinated.fascinatedutils.event.FascinatedEventBus;
import cc.fascinated.fascinatedutils.event.impl.ClientTickEvent;
import cc.fascinated.fascinatedutils.event.impl.lifecycle.ClientStoppingEvent;
import cc.fascinated.fascinatedutils.systems.config.io.AtomicFiles;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistry;
import cc.fascinated.fascinatedutils.systems.modules.impl.chat.ChatModule;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import meteordevelopment.orbit.EventHandler;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

@Slf4j
public class ChatHistory {

    private final ClientView clientView;
    private final ChatLog chatLog;

    private final Path historyPath;

    private static final int MAX_ENTRIES = 100;
    private static final int FLUSH_INTERVAL_TICKS = 200;
    private static final Executor HISTORY_WRITER = Executors.newSingleThreadExecutor(Thread.ofPlatform().name("Alumite-chat-history").daemon(true).factory());

    private final List<SavedLine> entries = new ArrayList<>();
    private final List<String> unparsedLines = new ArrayList<>();
    private int lastConnectionGeneration;
    private boolean dirty;
    private int ticksSinceFlush;
    /**
     * Set when the history file holds bytes this build could not read and could not be backed up, so saving would destroy them.
     */
    private boolean overwriteBlocked;
    private final Executor writeExecutor;
    /**
     * The newest queued write. Each write is chained after the one before, so an older snapshot never replaces a newer one.
     */
    private CompletableFuture<Void> pendingWrite = CompletableFuture.completedFuture(null);

    /**
     * True while saved messages are being re-added to chat, so they are not transformed or recorded again.
     */
    @Getter
    private boolean replaying;

    public ChatHistory(Path dataDirectory, ClientView clientView, ChatLog chatLog) {
        this(dataDirectory, clientView, chatLog, HISTORY_WRITER);
    }

    ChatHistory(Path dataDirectory, ClientView clientView, ChatLog chatLog, Executor writeExecutor) {
        this.writeExecutor = writeExecutor;
        this.clientView = clientView;
        this.chatLog = chatLog;
        historyPath = dataDirectory.resolve("chat_history.jsonl");
        load();
        FascinatedEventBus.INSTANCE.subscribe(this);
    }

    /**
     * Records a finished chat message so it can be restored in a later session.
     *
     * @param message the message exactly as it was shown in chat
     */
    public void record(TextLine message) {
        entries.add(encode(message));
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
        entries.set(entries.size() - 1, encode(message));
        dirty = true;
    }

    /**
     * Swaps a recorded message for the version chat now shows, so a translated line is saved in its translated form.
     * Does nothing when the original was not recorded, for example because it was trimmed from the history.
     *
     * @param original    the message that was recorded
     * @param replacement the message to record in its place
     */
    public void replaceLine(TextLine original, TextLine replacement) {
        for (int i = 0; i < entries.size(); i++) {
            if (entries.get(i).line() == original) {
                entries.set(i, encode(replacement));
                dirty = true;
                return;
            }
        }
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
        int connectionGeneration = clientView.connectionGeneration();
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
        // The game is about to exit and the writer is a daemon thread, so wait for every queued write.
        pendingWrite.join();
    }

    private void replay() {
        Optional<ChatModule> moduleOptional = ModuleRegistry.INSTANCE.getModule(ChatModule.class);
        if (moduleOptional.isEmpty() || !moduleOptional.get().isEnabled() || !moduleOptional.get().getSaveHistory().isEnabled() || entries.isEmpty()) {
            return;
        }
        List<SavedLine> snapshot = List.copyOf(entries);
        replaying = true;
        try {
            for (SavedLine entry : snapshot) {
                chatLog.addDirect(entry.line());
            }
            chatLog.addSessionMarker();
        } finally {
            replaying = false;
        }
    }

    /**
     * Encodes a message once, when it arrives. Encoding the whole history at every save would stall a client tick.
     */
    private SavedLine encode(TextLine message) {
        return new SavedLine(message, chatLog.encode(message).orElse(null));
    }

    private void trim() {
        while (entries.size() > MAX_ENTRIES) {
            entries.removeFirst();
        }
    }

    /**
     * Snapshots the history on the calling thread and queues the disk write.
     */
    void save() {
        if (overwriteBlocked) {
            return;
        }
        dirty = false;
        ticksSinceFlush = 0;
        StringBuilder content = new StringBuilder();
        for (SavedLine entry : entries) {
            if (entry.json() != null) {
                content.append(entry.json()).append(System.lineSeparator());
            }
        }
        for (String unparsedLine : unparsedLines) {
            content.append(unparsedLine).append(System.lineSeparator());
        }
        String snapshot = content.toString();
        pendingWrite = pendingWrite.thenRunAsync(() -> write(snapshot), writeExecutor);
    }

    private void write(String snapshot) {
        try {
            AtomicFiles.INSTANCE.writeAtomically(historyPath, snapshot);
        } catch (IOException | RuntimeException exception) {
            // Nothing may escape: a failed stage would stop every later write in the chain.
            log.warn("Failed to save chat history: {}", exception.toString());
        }
    }

    private void load() {
        if (!Files.exists(historyPath)) {
            return;
        }
        boolean fullyReadable;
        try {
            fullyReadable = loadBytes(Files.readAllBytes(historyPath));
        } catch (IOException exception) {
            log.warn("Failed to load chat history: {}", exception.toString());
            fullyReadable = false;
        }
        if (!fullyReadable) {
            preserveOriginalFile();
        }
        trim();
    }

    /**
     * Reads each line on its own, so one line that is not valid UTF-8 does not hide the lines around it.
     *
     * @param bytes the raw history file content
     * @return false when any line could not be decoded
     */
    private boolean loadBytes(byte[] bytes) {
        boolean fullyReadable = true;
        int lineStart = 0;
        for (int index = 0; index <= bytes.length; index++) {
            if (index < bytes.length && bytes[index] != '\n') {
                continue;
            }
            int lineEnd = index;
            if (lineEnd > lineStart && bytes[lineEnd - 1] == '\r') {
                lineEnd--;
            }
            fullyReadable &= loadLine(bytes, lineStart, lineEnd);
            lineStart = index + 1;
        }
        return fullyReadable;
    }

    /**
     * Decodes one line of the history file and adds it to the entries, or keeps it as unparsed text.
     *
     * @param bytes     the raw history file content
     * @param lineStart the index of the line's first byte
     * @param lineEnd   the index after the line's last byte, excluding the line break
     * @return false when the line is not valid UTF-8
     */
    private boolean loadLine(byte[] bytes, int lineStart, int lineEnd) {
        String line;
        try {
            line = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes, lineStart, lineEnd - lineStart))
                    .toString();
        } catch (CharacterCodingException exception) {
            log.warn("Skipping chat history line that is not valid UTF-8");
            return false;
        }
        if (line.isBlank()) {
            return true;
        }
        try {
            chatLog.decode(line).ifPresentOrElse(decoded -> entries.add(new SavedLine(decoded, line)), () -> {
                unparsedLines.add(line);
                log.warn("Skipping unreadable chat history line");
            });
        } catch (RuntimeException exception) {
            // Kept and written back on save so one bad line neither aborts the load nor erases the rest of the history.
            unparsedLines.add(line);
            log.warn("Skipping unreadable chat history line: {}", exception.toString());
        }
        return true;
    }

    /**
     * Copies the history file to a {@code .corrupt} backup before the next save replaces it. When the copy fails, saving
     * is blocked so the original file is never overwritten.
     */
    private void preserveOriginalFile() {
        try {
            Path backupPath = AtomicFiles.INSTANCE.quarantine(historyPath, true);
            log.warn("Chat history had unreadable content; original saved to {}", backupPath);
        } catch (IOException exception) {
            overwriteBlocked = true;
            log.warn("Chat history had unreadable content and could not be backed up; not overwriting it: {}", exception.toString());
        }
    }

    /**
     * A message and the text it is saved as.
     *
     * @param line the message as shown in chat
     * @param json the saved text, or null when the message cannot be saved
     */
    private record SavedLine(TextLine line, String json) {
    }
}

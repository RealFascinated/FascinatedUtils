package cc.fascinated.fascinatedutils.systems.config.io;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonIOException;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.Writer;
import java.nio.channels.Channels;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;

public class AtomicFiles {
    public static final AtomicFiles INSTANCE = new AtomicFiles();

    /**
     * Writes UTF-8 text to a temporary sibling, syncs it to disk and then moves it over the target, so readers never see a
     * partial file and a crash cannot leave an empty one. Does nothing during a client integration test so the scenario never
     * touches user files.
     *
     * @param target  the file to replace
     * @param content the text to write
     * @throws IOException if the file could not be written or moved into place
     */
    public void writeAtomically(Path target, String content) throws IOException {
        if (System.getProperty("alumite.integration.scenario") != null) {
            return;
        }
        writeThenMove(target, writer -> writer.write(content));
    }

    /**
     * Streams a JSON element as pretty-printed UTF-8 text to a temporary sibling, syncs it to disk and then moves it over
     * the target. The bytes written are the same as {@code gson.toJson(json)} written with {@link #writeAtomically(Path, String)},
     * but the text is never built as one large String.
     *
     * @param target the file to replace
     * @param json   the JSON to write
     * @param gson   the Gson instance that formats the JSON
     * @throws IOException if the file could not be written or moved into place
     */
    public void writeAtomically(Path target, JsonElement json, Gson gson) throws IOException {
        if (System.getProperty("alumite.integration.scenario") != null) {
            return;
        }
        writeThenMove(target, writer -> {
            try {
                gson.toJson(json, writer);
            } catch (JsonIOException exception) {
                if (exception.getCause() instanceof IOException cause) {
                    throw cause;
                }
                throw exception;
            }
        });
    }

    /**
     * Writes a temporary sibling and moves it over the target. The temporary file is created with owner-only permissions,
     * so the content is never readable by other users, and it is removed if writing fails.
     *
     * @param target        the file to replace
     * @param contentWriter writes the content to the temporary file
     * @throws IOException if the file could not be written or moved into place
     */
    private void writeThenMove(Path target, ContentWriter contentWriter) throws IOException {
        Path absoluteTarget = target.toAbsolutePath();
        Files.createDirectories(absoluteTarget.getParent());
        Path temporary = Files.createTempFile(absoluteTarget.getParent(), absoluteTarget.getFileName().toString(), ".tmp");
        try {
            try (FileChannel channel = FileChannel.open(temporary, StandardOpenOption.WRITE, StandardOpenOption.TRUNCATE_EXISTING)) {
                Writer writer = new BufferedWriter(Channels.newWriter(channel, StandardCharsets.UTF_8));
                contentWriter.writeTo(writer);
                writer.flush();
                channel.force(true);
            }
            moveIntoPlace(temporary, target);
        } catch (IOException | RuntimeException exception) {
            Files.deleteIfExists(temporary);
            throw exception;
        }
    }

    private void moveIntoPlace(Path temporary, Path target) throws IOException {
        try {
            Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException unsupported) {
            Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    /**
     * Sets an unreadable file aside as a {@code .corrupt} sibling so it is kept for recovery. An earlier backup is never
     * replaced: the next free {@code .corrupt}, {@code .corrupt.1}, {@code .corrupt.2} and so on is used.
     *
     * @param file              the file that could not be read or parsed
     * @param copyInsteadOfMove true to leave the original in place, false to move it
     * @return the {@code .corrupt} file that was written
     * @throws IOException if the file could not be copied or moved
     */
    public Path quarantine(Path file, boolean copyInsteadOfMove) throws IOException {
        Path corruptPath = nextFreeCorruptPath(file);
        if (copyInsteadOfMove) {
            Files.copy(file, corruptPath);
        } else {
            Files.move(file, corruptPath);
        }
        return corruptPath;
    }

    /**
     * Finds the first {@code .corrupt} sibling of a file that does not exist yet, without following links.
     *
     * @param file the file being backed up
     * @return the free backup path
     */
    private Path nextFreeCorruptPath(Path file) {
        Path candidate = file.resolveSibling(file.getFileName() + ".corrupt");
        for (int index = 1; Files.exists(candidate, LinkOption.NOFOLLOW_LINKS); index++) {
            candidate = file.resolveSibling(file.getFileName() + ".corrupt." + index);
        }
        return candidate;
    }

    /**
     * Writes content through a buffered writer for one temporary file.
     */
    @FunctionalInterface
    private interface ContentWriter {
        /**
         * Writes the content.
         *
         * @param writer the writer for the temporary file
         * @throws IOException if the content could not be written
         */
        void writeTo(Writer writer) throws IOException;
    }
}

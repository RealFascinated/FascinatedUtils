package cc.fascinated.fascinatedutils.systems.chat;

import cc.fascinated.fascinatedutils.event.FascinatedEventBus;
import cc.fascinated.fascinatedutils.event.impl.lifecycle.ClientStoppingEvent;
import cc.fascinated.fascinatedutils.platform.client.chat.ChatLog;
import cc.fascinated.fascinatedutils.platform.gui.text.TextLine;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Pins the bytes {@link ChatHistory} writes to {@code chat_history.jsonl}, with a stand-in codec in which a line's saved text
 * is its plain text. The real component codec is covered by the shared version tests. Each test works in a temporary
 * directory.
 */
class ChatHistoryBytesTest {
	private static final String UNREADABLE_LINE = "UNREADABLE";
	private static final String THROWING_LINE = "THROW boom";

	@TempDir
	Path temporaryDirectory;

	/**
	 * A chat line whose saved text is its plain text.
	 *
	 * @param plain the text of the line
	 */
	private record TestLine(String plain) implements TextLine {
		/**
		 * The width is not used by history, so the character count stands in for it.
		 *
		 * @return the character count of the text
		 */
		@Override
		public int width() {
			return plain.length();
		}

		/**
		 * Glyph bounds are not used by history.
		 *
		 * @return always null
		 */
		@Override
		public InkBounds inkBounds() {
			return null;
		}
	}

	/**
	 * A stand-in codec: a line is saved as its plain text. Text equal to {@code UNREADABLE} does not decode, and text that
	 * starts with {@code THROW} makes decoding throw.
	 */
	private static final class TestChatLog implements ChatLog {
		private int encodeCount;

		/**
		 * Unused by history.
		 */
		@Override
		public void removeNewest() {
		}

		/**
		 * Unused by history.
		 *
		 * @param line the line to compare
		 * @return always false
		 */
		@Override
		public boolean newestIs(TextLine line) {
			return false;
		}

		/**
		 * Unused by history.
		 *
		 * @param line        the line to replace
		 * @param replacement the line to show instead
		 * @return always false
		 */
		@Override
		public boolean replaceLine(TextLine line, TextLine replacement) {
			return false;
		}

		/**
		 * Unused by history.
		 *
		 * @param line the line to show
		 */
		@Override
		public void addDirect(TextLine line) {
		}

		/**
		 * Unused by history.
		 */
		@Override
		public void addSessionMarker() {
		}

		/**
		 * Saves a line as its plain text.
		 *
		 * @param line the line to save
		 * @return the plain text
		 */
		@Override
		public Optional<String> encode(TextLine line) {
			encodeCount++;
			return Optional.of(line.plain());
		}

		/**
		 * Reads a saved line back, failing for the two markers the tests use.
		 *
		 * @param json the saved text
		 * @return the line, or empty for the unreadable marker
		 */
		@Override
		public Optional<TextLine> decode(String json) {
			if (json.startsWith(THROWING_LINE)) {
				throw new IllegalStateException(json);
			}
			if (json.equals(UNREADABLE_LINE)) {
				return Optional.empty();
			}
			return Optional.of(new TestLine(json));
		}
	}

	/**
	 * Writes the history file with the given raw bytes.
	 *
	 * @param content the raw file content
	 * @throws IOException if the file cannot be written
	 */
	private void writeHistory(String content) throws IOException {
		Files.writeString(historyFile(), content, StandardCharsets.UTF_8);
	}

	/**
	 * Resolves the history file the repository uses.
	 *
	 * @return the history file path
	 */
	private Path historyFile() {
		return temporaryDirectory.resolve("chat_history.jsonl");
	}

	/**
	 * Builds the history over the temporary directory.
	 *
	 * @return the chat history
	 */
	private ChatHistory createHistory() {
		return new ChatHistory(temporaryDirectory, null, new TestChatLog());
	}

	/**
	 * Triggers the client-stopping save every history instance listens for.
	 */
	private static void stopClient() {
		FascinatedEventBus.INSTANCE.post(new ClientStoppingEvent());
	}

	/**
	 * Joins lines with the platform line separator, which is what the history writes after every line.
	 *
	 * @param lines the lines in file order
	 * @return the expected file content
	 */
	private static String expectedFile(String... lines) {
		StringBuilder content = new StringBuilder();
		for (String line : lines) {
			content.append(line).append(System.lineSeparator());
		}
		return content.toString();
	}

	/**
	 * Lines that do not decode are written after the readable lines, not where they were, and blank lines are dropped.
	 *
	 * @throws IOException if the test files cannot be read or written
	 */
	@Test
	void unparsedLinesAreMovedAfterReadableLinesAndBlankLinesDropped() throws IOException {
		writeHistory("one\n\n" + UNREADABLE_LINE + "\ntwo\n" + THROWING_LINE + "\n");
		createHistory();

		stopClient();

		Assertions.assertEquals(expectedFile("one", "two", UNREADABLE_LINE, THROWING_LINE), Files.readString(historyFile(), StandardCharsets.UTF_8));
	}

	/**
	 * A stop with no new messages still rewrites the file, which normalises a missing final newline.
	 *
	 * @throws IOException if the test files cannot be read or written
	 */
	@Test
	void stopWithoutChangesRewritesFileWithLineSeparators() throws IOException {
		writeHistory("one\ntwo");
		createHistory();

		stopClient();

		Assertions.assertEquals(expectedFile("one", "two"), Files.readString(historyFile(), StandardCharsets.UTF_8));
	}

	/**
	 * Only the newest 100 readable lines are kept; older ones are dropped on load.
	 *
	 * @throws IOException if the test files cannot be read or written
	 */
	@Test
	void historyIsTrimmedToNewestHundredLines() throws IOException {
		List<String> lines = new ArrayList<>();
		for (int index = 0; index < 101; index++) {
			lines.add("line " + index);
		}
		writeHistory(String.join("\n", lines) + "\n");
		createHistory();

		stopClient();

		List<String> expected = lines.subList(1, 101);
		Assertions.assertEquals(expectedFile(expected.toArray(String[]::new)), Files.readString(historyFile(), StandardCharsets.UTF_8));
	}

	/**
	 * A stacked duplicate replaces the newest recorded line, and replacing when nothing is recorded records the line.
	 *
	 * @throws IOException if the test files cannot be read
	 */
	@Test
	void replaceLastOverwritesNewestOrRecordsWhenEmpty() throws IOException {
		ChatHistory history = createHistory();
		history.replaceLast(new TestLine("first"));
		history.replaceLast(new TestLine("second"));

		stopClient();

		Assertions.assertEquals(expectedFile("second"), Files.readString(historyFile(), StandardCharsets.UTF_8));
	}

	/**
	 * Saving writes nothing on the calling thread, and a later snapshot wins even when the executor runs the newest
	 * queued task first.
	 *
	 * @throws IOException if the test files cannot be read
	 */
	@Test
	void queuedSavesLandInOrder() throws IOException {
		Deque<Runnable> queued = new ArrayDeque<>();
		AtomicBoolean runInline = new AtomicBoolean();
		ChatHistory history = new ChatHistory(temporaryDirectory, null, new TestChatLog(), task -> {
			if (runInline.get()) {
				task.run();
			}
			else {
				queued.add(task);
			}
		});
		history.record(new TestLine("older"));
		history.save();
		history.record(new TestLine("newer"));
		history.save();

		Assertions.assertFalse(Files.exists(historyFile()));

		while (!queued.isEmpty()) {
			queued.removeLast().run();
		}
		// This instance stays subscribed to the event bus, so later stops must not wait on a queue nobody drains.
		runInline.set(true);

		Assertions.assertEquals(expectedFile("older", "newer"), Files.readString(historyFile(), StandardCharsets.UTF_8));
	}

	/**
	 * A message is encoded once when it is recorded, so a save does not encode the whole history again.
	 *
	 * @throws IOException if the test files cannot be read or written
	 */
	@Test
	void savesDoNotEncodeAgain() throws IOException {
		writeHistory("loaded\n");
		TestChatLog chatLog = new TestChatLog();
		ChatHistory history = new ChatHistory(temporaryDirectory, null, chatLog);
		history.record(new TestLine("new"));
		history.save();
		history.save();

		stopClient();

		Assertions.assertEquals(1, chatLog.encodeCount);
		Assertions.assertEquals(expectedFile("loaded", "new"), Files.readString(historyFile(), StandardCharsets.UTF_8));
	}

	/**
	 * Client stop returns only after the background writes are on disk.
	 *
	 * @throws IOException if the test files cannot be read
	 */
	@Test
	void stopWaitsForSlowBackgroundWrites() throws IOException {
		Executor slowExecutor = CompletableFuture.delayedExecutor(100L, TimeUnit.MILLISECONDS);
		ChatHistory history = new ChatHistory(temporaryDirectory, null, new TestChatLog(), slowExecutor);
		history.record(new TestLine("first"));
		history.save();
		history.record(new TestLine("last"));

		stopClient();

		Assertions.assertEquals(expectedFile("first", "last"), Files.readString(historyFile(), StandardCharsets.UTF_8));
	}

	/**
	 * A line that is not valid UTF-8 does not stop the other lines from loading. The original bytes are kept in a
	 * {@code .corrupt} backup, and the next stop saves the readable lines without the bad one.
	 *
	 * @throws IOException if the test files cannot be read or written
	 */
	@Test
	void invalidUtf8LineKeepsReadableLinesAndBackupOfOriginalBytes() throws IOException {
		byte[] original = {'o', 'n', 'e', '\n', (byte) 0xFF, '\n', 't', 'w', 'o', '\n'};
		Files.write(historyFile(), original);
		createHistory();

		stopClient();

		Assertions.assertEquals(expectedFile("one", "two"), Files.readString(historyFile(), StandardCharsets.UTF_8));
		Assertions.assertArrayEquals(original, Files.readAllBytes(temporaryDirectory.resolve("chat_history.jsonl.corrupt")));
	}

	/**
	 * When the original bytes cannot be backed up, the history file is left untouched rather than overwritten.
	 *
	 * @throws IOException if the test files cannot be read or written
	 */
	@Test
	void unbackableHistoryIsNotOverwritten() throws IOException {
		Assumptions.assumeTrue(Files.getFileStore(temporaryDirectory).supportsFileAttributeView("posix"), "a read-only directory needs POSIX permissions");
		byte[] original = {'o', 'n', 'e', '\n', (byte) 0xFF, '\n'};
		Files.write(historyFile(), original);
		Files.setPosixFilePermissions(temporaryDirectory, PosixFilePermissions.fromString("r-x------"));
		try {
			Assumptions.assumeFalse(Files.isWritable(temporaryDirectory), "a read-only directory needs a non-root user");
			createHistory();

			stopClient();

			Assertions.assertArrayEquals(original, Files.readAllBytes(historyFile()));
		} finally {
			Files.setPosixFilePermissions(temporaryDirectory, PosixFilePermissions.fromString("rwx------"));
		}
	}
}

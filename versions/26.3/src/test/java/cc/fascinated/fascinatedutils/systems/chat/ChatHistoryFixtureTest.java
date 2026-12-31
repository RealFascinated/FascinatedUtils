package cc.fascinated.fascinatedutils.systems.chat;

import cc.fascinated.fascinatedutils.event.FascinatedEventBus;
import cc.fascinated.fascinatedutils.event.impl.lifecycle.ClientStoppingEvent;
import cc.fascinated.fascinatedutils.platform.chat.MinecraftChatLog;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Checks that chat history written by the pre-migration mod (the {@code main} branch serialiser: one vanilla component
 * codec JSON object per line) loads and is saved back with every line intact. Each test works on a copy in a temporary
 * directory.
 */
class ChatHistoryFixtureTest {
	/**
	 * Registers Minecraft's registries; the component codec needs them to read and write styled text.
	 */
	@BeforeAll
	static void bootstrapMinecraft() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	@TempDir
	Path temporaryDirectory;

	/**
	 * The checked-in pre-migration history loads and saves back with every line unchanged.
	 *
	 * @throws Exception if the fixture cannot be copied or read
	 */
	@Test
	void preMigrationChatHistoryLoadsAndSavesEveryLine() throws Exception {
		assertHistoryRoundTrips("fixtures/26.3/chat_history.jsonl");
	}

	/**
	 * Styled components keep their colour, bold, italic and nested children, and a line that is not a component is kept
	 * verbatim after the readable lines.
	 *
	 * @throws Exception if the fixture cannot be copied or read
	 */
	@Test
	void styledChatHistoryKeepsStylesAndUnreadableLines() throws Exception {
		assertHistoryRoundTrips("fixtures/26.3/chat_history_styled.jsonl");
	}

	/**
	 * Loads the fixture through {@link ChatHistory}, triggers a save on client stop, and checks the written lines match.
	 *
	 * @param fixtureResource the classpath path of the fixture
	 * @throws Exception if the fixture cannot be copied or read
	 */
	private void assertHistoryRoundTrips(String fixtureResource) throws Exception {
		Path fixtureFile = Path.of(Objects.requireNonNull(getClass().getClassLoader().getResource(fixtureResource)).toURI());
		Path historyFile = temporaryDirectory.resolve("chat_history.jsonl");
		Files.copy(fixtureFile, historyFile);

		// The client view is only read when a server connection is replayed, which these tests never do.
		new ChatHistory(temporaryDirectory, null, new MinecraftChatLog());
		FascinatedEventBus.INSTANCE.post(new ClientStoppingEvent());

		List<String> expectedLines = Files.readAllLines(fixtureFile, StandardCharsets.UTF_8);
		List<String> savedLines = Files.readAllLines(historyFile, StandardCharsets.UTF_8);
		Assertions.assertEquals(expectedLines.size(), savedLines.size());
		for (int index = 0; index < expectedLines.size(); index++) {
			assertSameLine(expectedLines.get(index), savedLines.get(index));
		}
	}

	/**
	 * Compares one history line. JSON lines are compared as parsed trees so key order and whitespace do not matter; a
	 * line that is not JSON must come back byte-for-byte.
	 *
	 * @param expectedLine the line from the fixture
	 * @param savedLine the line written back by the save
	 */
	private static void assertSameLine(String expectedLine, String savedLine) {
		JsonElement expectedJson;
		try {
			expectedJson = JsonParser.parseString(expectedLine);
		} catch (JsonParseException exception) {
			Assertions.assertEquals(expectedLine, savedLine);
			return;
		}
		Assertions.assertEquals(expectedJson, JsonParser.parseString(savedLine));
	}
}

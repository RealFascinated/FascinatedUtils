package cc.fascinated.fascinatedutils.systems.waypoint;

import cc.fascinated.fascinatedutils.Constants;
import cc.fascinated.fascinatedutils.common.color.SettingColor;
import cc.fascinated.fascinatedutils.platform.client.session.WorldIdentity;
import cc.fascinated.fascinatedutils.platform.client.view.ClientView;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Pins the bytes {@link WaypointRepository} writes and its handling of unreadable, corrupt and partly valid files, plus the
 * one-time singleplayer key migration. Golden files are compared byte for byte. Each test works in a temporary directory.
 */
class WaypointRepositoryBytesTest {
	private static final UUID SECOND_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
	private static final String SERVER_KEY = "server.example";

	@TempDir
	Path temporaryDirectory;

	/**
	 * Builds a client view double that answers the given values by method name and returns a zero value otherwise.
	 *
	 * @param answers the value to return for each method name
	 * @return the client view
	 */
	private static ClientView clientView(Map<String, Object> answers) {
		return (ClientView) Proxy.newProxyInstance(ClientView.class.getClassLoader(), new Class<?>[] {ClientView.class},
				(proxy, method, arguments) -> answers.getOrDefault(method.getName(), zeroValueOf(method.getReturnType())));
	}

	/**
	 * Builds a world identity double that answers the given values by method name.
	 *
	 * @param answers the value to return for each method name
	 * @return the world identity
	 */
	private static WorldIdentity worldIdentity(Map<String, Object> answers) {
		return (WorldIdentity) Proxy.newProxyInstance(WorldIdentity.class.getClassLoader(), new Class<?>[] {WorldIdentity.class},
				(proxy, method, arguments) -> answers.getOrDefault(method.getName(), zeroValueOf(method.getReturnType())));
	}

	/**
	 * The zero value of a return type, used for methods a test does not configure.
	 *
	 * @param type the return type
	 * @return the zero value
	 */
	private static Object zeroValueOf(Class<?> type) {
		if (type == boolean.class) {
			return false;
		}
		if (type == int.class) {
			return 0;
		}
		if (type == String.class) {
			return "";
		}
		return null;
	}

	/**
	 * Reads a golden file from the test resources as text.
	 *
	 * @param name the file name below {@code fixtures/waypoints/}
	 * @return the golden file content
	 * @throws IOException if the resource cannot be read
	 */
	private static String readGolden(String name) throws IOException {
		try (InputStream stream = WaypointRepositoryBytesTest.class.getClassLoader().getResourceAsStream("fixtures/waypoints/" + name)) {
			Assertions.assertNotNull(stream, "missing golden " + name);
			return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
		}
	}

	/**
	 * Writes a waypoints file with the given content.
	 *
	 * @param content the raw file content
	 * @return the file path
	 * @throws IOException if the file cannot be written
	 */
	private Path writeWaypointsFile(String content) throws IOException {
		Path file = temporaryDirectory.resolve("waypoints.json");
		Files.writeString(file, content, StandardCharsets.UTF_8);
		return file;
	}

	/**
	 * Builds a repository on a server with no singleplayer world loaded.
	 *
	 * @param file the waypoints file
	 * @return the repository
	 */
	private WaypointRepository serverRepository(Path file) {
		return new WaypointRepository(file, clientView(Map.of("isSingleplayer", false)),
				worldIdentity(Map.of("worldKey", SERVER_KEY, "legacySingleplayerKey", "")));
	}

	/**
	 * Loading the golden file and saving it again writes the same bytes, so the pretty layout, key order and number text
	 * are all pinned.
	 *
	 * @throws IOException if the test files cannot be read or written
	 */
	@Test
	void goldenFileRoundTripsByteForByte() throws IOException {
		Path file = writeWaypointsFile(readGolden("waypoints_two.json"));
		WaypointRepository repository = serverRepository(file);

		repository.save();

		Assertions.assertEquals(2, repository.list().size());
		Assertions.assertEquals(readGolden("waypoints_two.json"), Files.readString(file, StandardCharsets.UTF_8));
	}

	/**
	 * Whole-number coordinates are written as doubles (for example {@code 1.0}); the stored number text is replaced on the
	 * next save.
	 *
	 * @throws IOException if the test files cannot be read or written
	 */
	@Test
	void storedIntegerCoordinatesAreWrittenAsDoubles() throws IOException {
		String stored = "[{\"id\": \"11111111-1111-1111-1111-111111111111\", \"type\": \"NORMAL\", \"name\": \"Int\", \"world_key\": \"" + SERVER_KEY
				+ "\", \"x\": 1, \"y\": 2, \"z\": 3, \"dimension\": \"minecraft:overworld\", \"visible\": true, \"color\": {\"r\": 1, \"g\": 2, \"b\": 3, \"a\": 4, \"rainbow\": false}}]";
		Path file = writeWaypointsFile(stored);

		serverRepository(file).save();

		Assertions.assertTrue(Files.readString(file, StandardCharsets.UTF_8).contains("\"x\": 1.0,"));
	}

	/**
	 * Deleting a waypoint removes only that entry, and the remaining entry keeps its bytes. A second delete of the same
	 * id finds nothing and writes nothing.
	 *
	 * @throws IOException if the test files cannot be read or written
	 */
	@Test
	void deleteWritesRemainingEntriesOnly() throws IOException {
		Path file = writeWaypointsFile(readGolden("waypoints_two.json"));
		WaypointRepository repository = serverRepository(file);

		Assertions.assertTrue(repository.delete(SECOND_ID));
		Assertions.assertFalse(repository.delete(SECOND_ID));

		Assertions.assertEquals(readGolden("waypoints_one.json"), Files.readString(file, StandardCharsets.UTF_8));
	}

	/**
	 * An empty file loads as no waypoints, and the next save writes an empty array.
	 *
	 * @throws IOException if the test files cannot be read or written
	 */
	@Test
	void emptyFileLoadsAsNoWaypointsAndSavesEmptyArray() throws IOException {
		Path file = writeWaypointsFile("");
		WaypointRepository repository = serverRepository(file);

		Assertions.assertTrue(repository.list().isEmpty());
		repository.save();

		Assertions.assertEquals("[]", Files.readString(file, StandardCharsets.UTF_8));
	}

	/**
	 * A file whose top level is not an array is moved to {@code .corrupt}, and the repository starts empty.
	 *
	 * @throws IOException if the test files cannot be read
	 */
	@Test
	void nonArrayFileIsMovedAsideAndRepositoryStartsEmpty() throws IOException {
		String original = "{\"not\": \"an array\"}";
		Path file = writeWaypointsFile(original);

		WaypointRepository repository = serverRepository(file);

		Assertions.assertTrue(repository.list().isEmpty());
		Assertions.assertFalse(Files.exists(file));
		Assertions.assertEquals(original, Files.readString(temporaryDirectory.resolve("waypoints.json.corrupt"), StandardCharsets.UTF_8));
	}

	/**
	 * A file that cannot be read as UTF-8 blocks saving for the session, so the unreadable bytes are not replaced by the
	 * waypoints created in this session.
	 *
	 * @throws IOException if the test files cannot be read or written
	 */
	@Test
	void unreadableFileBlocksSavesForTheSession() throws IOException {
		byte[] original = {'[', (byte) 0xFF, ']'};
		Path file = temporaryDirectory.resolve("waypoints.json");
		Files.write(file, original);
		WaypointRepository repository = serverRepository(file);

		repository.create("New", WaypointType.NORMAL, 1, 2, 3, "minecraft:overworld", new SettingColor(1, 2, 3, 4, false));

		Assertions.assertArrayEquals(original, Files.readAllBytes(file));
	}

	/**
	 * An entry that does not deserialise is kept verbatim and written after the valid entries, so one bad entry does not
	 * erase the rest. Here the bad entry is first in the file and last after the save.
	 *
	 * @throws IOException if the test files cannot be read or written
	 */
	@Test
	void badEntryIsKeptAndWrittenAfterValidEntries() throws IOException {
		JsonObject badEntry = JsonParser.parseString("{\"id\": \"" + SECOND_ID + "\", \"type\": \"NORMAL\", \"world_key\": \"" + SERVER_KEY + "\"}").getAsJsonObject();
		JsonArray storedWithBadFirst = new JsonArray();
		storedWithBadFirst.add(badEntry);
		JsonParser.parseString(readGolden("waypoints_two.json")).getAsJsonArray().forEach(storedWithBadFirst::add);
		Path file = writeWaypointsFile(Constants.GSON.toJson(storedWithBadFirst));

		serverRepository(file).save();

		JsonArray expected = JsonParser.parseString(readGolden("waypoints_two.json")).getAsJsonArray();
		expected.add(badEntry);
		Assertions.assertEquals(Constants.GSON.toJson(expected), Files.readString(file, StandardCharsets.UTF_8));
	}

	/**
	 * On the first read in a singleplayer world, waypoints stored under the old display-name key move to the save-folder
	 * key, and the file is saved with the new key.
	 *
	 * @throws IOException if the test files cannot be read or written
	 */
	@Test
	void legacySingleplayerKeyIsMigratedOnFirstRead() throws IOException {
		Path file = writeWaypointsFile(readGolden("waypoints_two.json").replace(SERVER_KEY, "sp:Old Name"));
		WaypointRepository repository = new WaypointRepository(file, clientView(Map.of("isSingleplayer", true)),
				worldIdentity(Map.of("worldKey", "sp:save_folder", "legacySingleplayerKey", "sp:Old Name")));

		List<Waypoint> current = repository.getForCurrentWorldKey();

		Assertions.assertEquals(2, current.size());
		String saved = Files.readString(file, StandardCharsets.UTF_8);
		Assertions.assertTrue(saved.contains("\"world_key\": \"sp:save_folder\""));
		Assertions.assertFalse(saved.contains("sp:Old Name"));
	}

	/**
	 * The legacy migration does not run when the new key already holds waypoints, so the old entries keep their key.
	 *
	 * @throws IOException if the test files cannot be read
	 */
	@Test
	void legacyMigrationSkippedWhenNewKeyAlreadyHasWaypoints() throws IOException {
		JsonArray stored = JsonParser.parseString(readGolden("waypoints_two.json")).getAsJsonArray();
		stored.get(0).getAsJsonObject().addProperty("world_key", "sp:save_folder");
		stored.get(1).getAsJsonObject().addProperty("world_key", "sp:Old Name");
		Path file = writeWaypointsFile(Constants.GSON.toJson(stored));
		WaypointRepository repository = new WaypointRepository(file, clientView(Map.of("isSingleplayer", true)),
				worldIdentity(Map.of("worldKey", "sp:save_folder", "legacySingleplayerKey", "sp:Old Name")));

		List<Waypoint> current = repository.getForCurrentWorldKey();

		Assertions.assertEquals(1, current.size());
		Assertions.assertEquals("sp:Old Name", repository.list().get(1).getWorldKey());
	}
}

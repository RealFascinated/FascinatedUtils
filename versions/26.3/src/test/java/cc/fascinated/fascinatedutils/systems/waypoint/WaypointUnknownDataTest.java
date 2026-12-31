package cc.fascinated.fascinatedutils.systems.waypoint;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Checks that waypoints keep an unknown type and unknown fields through a save (D15). Each test works on a file in a
 * temporary directory.
 */
class WaypointUnknownDataTest {
	private static final String FUTURE_TYPE_ID = "0b6f4c1e-2a3d-4e5f-8a9b-1c2d3e4f5a6b";
	private static final String KNOWN_ID = "7c8d9e0f-1a2b-4c3d-9e8f-7a6b5c4d3e2f";

	/**
	 * Registers Minecraft's registries; the code under test logs through the mod's client class, which needs them.
	 */
	@BeforeAll
	static void bootstrapMinecraft() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	@TempDir
	Path temporaryDirectory;

	/**
	 * D15: a waypoint with an unknown type and a known waypoint with an unknown field both survive a save.
	 *
	 * @throws IOException if the test file cannot be written or read
	 */
	@Test
	void unknownTypeAndFieldSurviveSave() throws IOException {
		Path waypointsFile = temporaryDirectory.resolve("waypoints.json");
		String futureTypeEntry = "{\"id\": \"" + FUTURE_TYPE_ID + "\", \"type\": \"FUTURE_TYPE\", \"name\": \"later\", \"world_key\": \"server\", \"x\": 1, \"y\": 2, \"z\": 3, \"dimension\": \"minecraft:overworld\", \"visible\": true, \"color\": {\"r\": 1, \"g\": 2, \"b\": 3, \"a\": 4, \"rainbow\": false}}";
		String knownEntry = "{\"id\": \"" + KNOWN_ID + "\", \"type\": \"NORMAL\", \"name\": \"known\", \"world_key\": \"server\", \"x\": 1, \"y\": 2, \"z\": 3, \"dimension\": \"minecraft:overworld\", \"visible\": true, \"future_field\": {\"k\": 5}, \"color\": {\"r\": 1, \"g\": 2, \"b\": 3, \"a\": 4, \"rainbow\": false}}";
		Files.writeString(waypointsFile, "[" + futureTypeEntry + ", " + knownEntry + "]", StandardCharsets.UTF_8);

		WaypointRepository repository = new WaypointRepository(waypointsFile, WaypointFixtureTest.NEUTRAL_CLIENT_VIEW, WaypointFixtureTest.NEUTRAL_WORLD_IDENTITY);
		repository.save();

		JsonArray saved = JsonParser.parseString(Files.readString(waypointsFile, StandardCharsets.UTF_8)).getAsJsonArray();
		Assertions.assertTrue(containsEntry(saved, JsonParser.parseString(futureTypeEntry)));
		JsonObject savedKnown = findById(saved, KNOWN_ID);
		Assertions.assertNotNull(savedKnown);
		Assertions.assertEquals(JsonParser.parseString("{\"k\": 5}"), savedKnown.get("future_field"));
		Assertions.assertEquals("known", savedKnown.get("name").getAsString());
	}

	/**
	 * Checks whether an array holds an element equal to the expected one.
	 *
	 * @param array    the array to search
	 * @param expected the element to look for
	 * @return true when an equal element exists
	 */
	private static boolean containsEntry(JsonArray array, JsonElement expected) {
		for (JsonElement element : array) {
			if (element.equals(expected)) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Finds a waypoint object by its id.
	 *
	 * @param array the waypoints array
	 * @param id    the waypoint id to find
	 * @return the matching object, or null when none has that id
	 */
	private static JsonObject findById(JsonArray array, String id) {
		for (JsonElement element : array) {
			JsonObject object = element.getAsJsonObject();
			if (id.equals(object.get("id").getAsString())) {
				return object;
			}
		}
		return null;
	}
}

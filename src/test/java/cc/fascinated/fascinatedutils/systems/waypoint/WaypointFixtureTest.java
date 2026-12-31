package cc.fascinated.fascinatedutils.systems.waypoint;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Round-trips the checked-in waypoints fixture through {@link WaypointRepository} (D3) and checks that a corrupt file is
 * moved aside (D14). Every test works on a copy in a temporary directory.
 */
class WaypointFixtureTest {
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
	 * Reads a JSON file into a tree so two files can be compared without regard to whitespace or key order.
	 *
	 * @param file the file to read
	 * @return the parsed JSON
	 * @throws IOException if the file cannot be read
	 */
	private static JsonElement readJson(Path file) throws IOException {
		return JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8));
	}

	/**
	 * D3: loading the fixture waypoints and saving them again leaves the JSON semantically equal.
	 *
	 * @throws Exception if the fixture cannot be copied or read
	 */
	@Test
	void waypointFixtureLoadAndSaveIsSemanticallyEqual() throws Exception {
		Path fixtureFile = Path.of(Objects.requireNonNull(getClass().getClassLoader().getResource("fixtures/26.3/waypoints.json")).toURI());
		Path waypointsFile = temporaryDirectory.resolve("waypoints.json");
		Files.copy(fixtureFile, waypointsFile);

		WaypointRepository.init(waypointsFile);
		WaypointRepository.save();

		Assertions.assertEquals(readJson(fixtureFile), readJson(waypointsFile));
	}

	/**
	 * D14: a corrupt waypoints file is moved to {@code waypoints.json.corrupt} and no waypoints are loaded from it.
	 *
	 * @throws Exception if the test files cannot be written or read
	 */
	@Test
	void corruptWaypointsAreQuarantined() throws Exception {
		Path waypointsFile = temporaryDirectory.resolve("waypoints.json");
		String corruptContent = "[{\"id\": ";
		Files.writeString(waypointsFile, corruptContent, StandardCharsets.UTF_8);

		WaypointRepository.init(waypointsFile);

		Assertions.assertFalse(Files.exists(waypointsFile));
		Assertions.assertEquals(corruptContent, Files.readString(temporaryDirectory.resolve("waypoints.json.corrupt"), StandardCharsets.UTF_8));
		Assertions.assertTrue(WaypointRepository.list().isEmpty());
	}
}

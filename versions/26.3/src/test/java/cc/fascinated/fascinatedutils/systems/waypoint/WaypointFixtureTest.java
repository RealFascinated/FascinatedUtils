package cc.fascinated.fascinatedutils.systems.waypoint;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import net.minecraft.SharedConstants;
import cc.fascinated.fascinatedutils.platform.client.view.ClientView;
import cc.fascinated.fascinatedutils.platform.client.session.WorldIdentity;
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

	/** Neutral client state; loading and saving the file never read it. */
	static final ClientView NEUTRAL_CLIENT_VIEW = new ClientView() {
		@Override
		public boolean inWorld() {
			return false;
		}

		@Override
		public boolean isSingleplayer() {
			return false;
		}

		@Override
		public boolean isPaused() {
			return false;
		}

		@Override
		public boolean screenOpen() {
			return false;
		}

		@Override
		public String serverAddress() {
			return "";
		}

		@Override
		public int pingMillis() {
			return 0;
		}

		@Override
		public String serverBrand() {
			return "";
		}

		@Override
		public int connectionGeneration() {
			return 0;
		}
	};

	/** Neutral world identity; loading and saving the file never read it. */
	static final WorldIdentity NEUTRAL_WORLD_IDENTITY = new WorldIdentity() {
		@Override
		public String worldKey() {
			return "";
		}

		@Override
		public int sessionGeneration() {
			return 0;
		}

		@Override
		public String legacySingleplayerKey() {
			return "";
		}
	};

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

		WaypointRepository repository = new WaypointRepository(waypointsFile, NEUTRAL_CLIENT_VIEW, NEUTRAL_WORLD_IDENTITY);
		repository.save();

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

		WaypointRepository repository = new WaypointRepository(waypointsFile, NEUTRAL_CLIENT_VIEW, NEUTRAL_WORLD_IDENTITY);

		Assertions.assertFalse(Files.exists(waypointsFile));
		Assertions.assertEquals(corruptContent, Files.readString(temporaryDirectory.resolve("waypoints.json.corrupt"), StandardCharsets.UTF_8));
		Assertions.assertTrue(repository.list().isEmpty());
	}
}

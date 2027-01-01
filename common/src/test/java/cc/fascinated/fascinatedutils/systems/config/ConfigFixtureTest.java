package cc.fascinated.fascinatedutils.systems.config;

import cc.fascinated.fascinatedutils.Constants;
import cc.fascinated.fascinatedutils.systems.config.impl.config.FascinatedConfig;
import cc.fascinated.fascinatedutils.systems.config.impl.profiles.Profile;
import cc.fascinated.fascinatedutils.systems.config.impl.profiles.ProfileRepository;
import cc.fascinated.fascinatedutils.systems.hud.ModuleHudState;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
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
 * Round-trips the checked-in config and profile fixtures through the real persistence code (D3) and checks that corrupt
 * files are moved aside instead of being overwritten (D14). Every test works on a copy in a temporary directory.
 */
class ConfigFixtureTest {
	private static final String FIXTURE_ROOT = "fixtures/26.3/";
	private static final String PROFILE_FILE_NAME = "460863b5-00e6-4d98-9855-83bdd71ad3ff.json";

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
	 * Loads a fixture resource as a file path so the code under test reads it like a real file.
	 *
	 * @param relativePath the path below the fixture root
	 * @return the resource as a file path
	 * @throws URISyntaxException if the resource URL is not a valid URI
	 */
	private static Path fixture(String relativePath) throws URISyntaxException {
		return Path.of(Objects.requireNonNull(ConfigFixtureTest.class.getClassLoader().getResource(FIXTURE_ROOT + relativePath)).toURI());
	}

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
	 * D3: loading the fixture config and saving it again leaves the JSON semantically equal.
	 *
	 * @throws Exception if the fixture cannot be copied or read
	 */
	@Test
	void configFixtureLoadAndSaveIsSemanticallyEqual() throws Exception {
		Path configFile = temporaryDirectory.resolve("config.json");
		Files.copy(fixture("config.json"), configFile);

		ConfigManager<FascinatedConfig> configManager = new ConfigManager<>(configFile, FascinatedConfig.class, FascinatedConfig::defaults, Constants.GSON);
		configManager.load();
		configManager.save();

		Assertions.assertEquals(readJson(fixture("config.json")), readJson(configFile));
	}

	/**
	 * D3: a profile from the fixture serialises back to the same JSON.
	 *
	 * @throws Exception if the fixture cannot be read or written
	 */
	@Test
	void profileFixtureLoadAndSaveIsSemanticallyEqual() throws Exception {
		Path profilesDirectory = temporaryDirectory.resolve("profiles");
		Path profileSource = fixture("profiles/" + PROFILE_FILE_NAME);
		Profile profile = Profile.defaults().deserialize(readJson(profileSource), Constants.GSON);

		ConfigManager<FascinatedConfig> configManager = new ConfigManager<>(temporaryDirectory.resolve("config.json"), FascinatedConfig.class, FascinatedConfig::defaults, Constants.GSON);
		configManager.load();
		ProfileRepository profileRepository = new ProfileRepository(profilesDirectory, Constants.GSON, configManager);
		profileRepository.writeProfile(profile, profilesDirectory);

		Assertions.assertEquals(readJson(profileSource), readJson(profilesDirectory.resolve(PROFILE_FILE_NAME)));
	}

	/**
	 * D14: a corrupt config is copied to {@code config.json.corrupt} and defaults are written in its place.
	 *
	 * @throws Exception if the test files cannot be written or read
	 */
	@Test
	void corruptConfigIsQuarantined() throws Exception {
		Path configFile = temporaryDirectory.resolve("config.json");
		String corruptContent = "{ \"version\": 1, \"settings\": ";
		Files.writeString(configFile, corruptContent, StandardCharsets.UTF_8);

		ConfigManager<FascinatedConfig> configManager = new ConfigManager<>(configFile, FascinatedConfig.class, FascinatedConfig::defaults, Constants.GSON);
		configManager.load();

		Assertions.assertEquals(corruptContent, Files.readString(temporaryDirectory.resolve("config.json.corrupt"), StandardCharsets.UTF_8));
		Assertions.assertTrue(readJson(configFile).isJsonObject());
	}

	/**
	 * D14: a corrupt profile file is moved to {@code <name>.json.corrupt} and is not listed as a profile.
	 *
	 * @throws Exception if the test files cannot be written or read
	 */
	@Test
	void corruptProfileIsQuarantined() throws Exception {
		Path profilesDirectory = temporaryDirectory.resolve("profiles");
		Files.createDirectories(profilesDirectory);
		Path profileFile = profilesDirectory.resolve(PROFILE_FILE_NAME);
		String corruptContent = "[1, 2";
		Files.writeString(profileFile, corruptContent, StandardCharsets.UTF_8);

		ConfigManager<FascinatedConfig> configManager = new ConfigManager<>(temporaryDirectory.resolve("config.json"), FascinatedConfig.class, FascinatedConfig::defaults, Constants.GSON);
		configManager.load();
		ProfileRepository profileRepository = new ProfileRepository(profilesDirectory, Constants.GSON, configManager);
		profileRepository.refreshCache();

		Assertions.assertFalse(Files.exists(profileFile));
		Assertions.assertEquals(corruptContent, Files.readString(profilesDirectory.resolve(PROFILE_FILE_NAME + ".corrupt"), StandardCharsets.UTF_8));
		Assertions.assertTrue(profileRepository.listProfiles().isEmpty());
	}

	/**
	 * D3 for HUD layout: every saved panel layout in the fixture is read into {@link ModuleHudState} and written back unchanged.
	 *
	 * @throws Exception if the fixture cannot be read
	 */
	@Test
	void hudPanelLayoutFixtureRoundTripsThroughModuleHudState() throws Exception {
		JsonObject settings = readJson(fixture("profiles/" + PROFILE_FILE_NAME)).getAsJsonObject().getAsJsonObject("settings");
		int panelCount = 0;
		for (String moduleKey : settings.keySet()) {
			JsonObject hudPanels = settings.getAsJsonObject(moduleKey).has("hudPanels") ? settings.getAsJsonObject(moduleKey).getAsJsonObject("hudPanels") : null;
			if (hudPanels == null) {
				continue;
			}
			for (String panelId : hudPanels.keySet()) {
				ModuleHudState hudState = new ModuleHudState();
				hudState.readJson(hudPanels.getAsJsonObject(panelId));
				Assertions.assertEquals(hudPanels.get(panelId), hudState.toJson(), panelId);
				panelCount++;
			}
		}
		Assertions.assertEquals(18, panelCount);
	}
}

package cc.fascinated.fascinatedutils.systems.config;

import cc.fascinated.fascinatedutils.Constants;
import cc.fascinated.fascinatedutils.systems.config.impl.config.FascinatedConfig;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Checks that the root config keeps data this build does not understand (D13 and root fields). Each test works on a
 * file in a temporary directory.
 */
class ConfigUnknownDataTest {
	@TempDir
	Path temporaryDirectory;

	/**
	 * D13: a config written by a newer build throws on load and the file is left exactly as it was.
	 *
	 * @throws IOException if the test file cannot be written or read
	 */
	@Test
	void newerConfigVersionThrowsAndLeavesFileUntouched() throws IOException {
		Path configFile = temporaryDirectory.resolve("config.json");
		String newerContent = "{\"version\": 99, \"settings\": {}}";
		Files.writeString(configFile, newerContent, StandardCharsets.UTF_8);
		ConfigManager<FascinatedConfig> configManager = new ConfigManager<>(configFile, FascinatedConfig.class, FascinatedConfig::defaults, Constants.GSON);

		Assertions.assertThrows(IllegalStateException.class, configManager::load);

		Assertions.assertEquals(newerContent, Files.readString(configFile, StandardCharsets.UTF_8));
		Assertions.assertFalse(Files.exists(temporaryDirectory.resolve("config.json.corrupt")));
	}

	/**
	 * Root keys this build does not know survive a save, and clearing the active profile removes the stored id.
	 *
	 * @throws Exception if the test file cannot be written or read
	 */
	@Test
	void unknownRootFieldSurvivesSaveAndClearedProfileIsWritten() throws Exception {
		Path configFile = temporaryDirectory.resolve("config.json");
		UUID activeProfileId = UUID.fromString("460863b5-00e6-4d98-9855-83bdd71ad3ff");
		String storedContent = "{\"version\": 1, \"active_profile_id\": \"" + activeProfileId + "\", \"future_root\": {\"a\": 1}, \"settings\": {}}";
		Files.writeString(configFile, storedContent, StandardCharsets.UTF_8);
		ConfigManager<FascinatedConfig> configManager = new ConfigManager<>(configFile, FascinatedConfig.class, FascinatedConfig::defaults, Constants.GSON);
		configManager.load();

		configManager.updateAndSave(new FascinatedConfig(null, new JsonObject()));

		JsonObject savedRoot = JsonParser.parseString(Files.readString(configFile, StandardCharsets.UTF_8)).getAsJsonObject();
		Assertions.assertEquals(JsonParser.parseString("{\"a\": 1}"), savedRoot.get("future_root"));
		Assertions.assertFalse(savedRoot.has("active_profile_id"));
	}
}

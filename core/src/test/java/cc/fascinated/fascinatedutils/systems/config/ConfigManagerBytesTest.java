package cc.fascinated.fascinatedutils.systems.config;

import cc.fascinated.fascinatedutils.Constants;
import cc.fascinated.fascinatedutils.systems.config.impl.config.FascinatedConfig;
import cc.fascinated.fascinatedutils.systems.config.io.GsonSerializable;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.UUID;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Pins the bytes and recovery paths of {@link ConfigManager} for the root config, the way it runs on disk. Golden files are
 * compared byte for byte. Each test works in a temporary directory.
 */
class ConfigManagerBytesTest {
	private static final UUID PROFILE_ID = UUID.fromString("460863b5-00e6-4d98-9855-83bdd71ad3ff");

	@TempDir
	Path temporaryDirectory;

	/**
	 * A root config whose code version is 2, so a file at version 1 is behind and gets saved again.
	 *
	 * @param label a stored label
	 */
	@ConfigVersion(2)
	record VersionedConfig(String label) implements GsonSerializable<VersionedConfig> {
		/**
		 * Writes the label under its key.
		 *
		 * @param gson the Gson instance used to serialise values
		 * @return the JSON object holding the label
		 */
		@Override
		public JsonElement serialize(Gson gson) {
			JsonObject root = new JsonObject();
			root.addProperty("label", label);
			return root;
		}

		/**
		 * Reads the label back.
		 *
		 * @param data the stored JSON object
		 * @param gson the Gson instance used to deserialise values
		 * @return the config built from the stored label
		 */
		@Override
		public VersionedConfig deserialize(JsonElement data, Gson gson) {
			return new VersionedConfig(data.getAsJsonObject().get("label").getAsString());
		}
	}

	/**
	 * Reads a golden file from the test resources as text.
	 *
	 * @param name the file name below {@code fixtures/config/}
	 * @return the golden file content
	 * @throws IOException if the resource cannot be read
	 */
	private static String readGolden(String name) throws IOException {
		try (InputStream stream = ConfigManagerBytesTest.class.getClassLoader().getResourceAsStream("fixtures/config/" + name)) {
			Assertions.assertNotNull(stream, "missing golden " + name);
			return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
		}
	}

	/**
	 * Builds a manager for the root config at the given path.
	 *
	 * @param configPath the config file path
	 * @return the manager, not yet loaded
	 */
	private static ConfigManager<FascinatedConfig> fascinatedManager(Path configPath) {
		return new ConfigManager<>(configPath, FascinatedConfig.class, FascinatedConfig::defaults, Constants.GSON);
	}

	/**
	 * A missing file is created from the defaults, and the bytes written are the golden defaults.
	 *
	 * @throws IOException if the test files cannot be read
	 */
	@Test
	void missingFileIsCreatedWithDefaultBytes() throws IOException {
		Path configPath = temporaryDirectory.resolve("config.json");

		fascinatedManager(configPath).load();

		Assertions.assertEquals(readGolden("config_defaults.json"), Files.readString(configPath, StandardCharsets.UTF_8));
	}

	/**
	 * A saved config with an active profile and settings is written as the golden bytes, and loading that file then saving
	 * again writes the same bytes.
	 *
	 * @throws IOException if the test files cannot be read or written
	 */
	@Test
	void savedValuesMatchGoldenBytesAndSurviveReload() throws IOException {
		Path configPath = temporaryDirectory.resolve("config.json");
		JsonObject settings = JsonParser.parseString("{\"hud_scale\": 1.5, \"chat_save_history\": false}").getAsJsonObject();
		ConfigManager<FascinatedConfig> manager = fascinatedManager(configPath);
		manager.load();

		manager.updateAndSave(new FascinatedConfig(PROFILE_ID, settings));
		String savedText = Files.readString(configPath, StandardCharsets.UTF_8);
		ConfigManager<FascinatedConfig> reloaded = fascinatedManager(configPath);
		reloaded.load();
		reloaded.save();

		Assertions.assertEquals(readGolden("config_saved.json"), savedText);
		Assertions.assertEquals(PROFILE_ID, reloaded.getCurrent().activeProfileId());
		Assertions.assertEquals(settings, reloaded.getCurrent().globalSettings());
		Assertions.assertEquals(savedText, Files.readString(configPath, StandardCharsets.UTF_8));
	}

	/**
	 * An empty file is not a JSON object, so it is copied to {@code .corrupt} and the defaults replace it.
	 *
	 * @throws IOException if the test files cannot be written or read
	 */
	@Test
	void emptyFileIsBackedUpAndDefaultsWritten() throws IOException {
		Path configPath = temporaryDirectory.resolve("config.json");
		Files.writeString(configPath, "", StandardCharsets.UTF_8);

		fascinatedManager(configPath).load();

		Assertions.assertEquals("", Files.readString(temporaryDirectory.resolve("config.json.corrupt"), StandardCharsets.UTF_8));
		Assertions.assertEquals(readGolden("config_defaults.json"), Files.readString(configPath, StandardCharsets.UTF_8));
	}

	/**
	 * Text that is not JSON is backed up and replaced by the defaults.
	 *
	 * @throws IOException if the test files cannot be written or read
	 */
	@Test
	void garbageFileIsBackedUpAndDefaultsWritten() throws IOException {
		Path configPath = temporaryDirectory.resolve("config.json");
		Files.writeString(configPath, "not json at all", StandardCharsets.UTF_8);

		fascinatedManager(configPath).load();

		Assertions.assertEquals("not json at all", Files.readString(temporaryDirectory.resolve("config.json.corrupt"), StandardCharsets.UTF_8));
		Assertions.assertEquals(readGolden("config_defaults.json"), Files.readString(configPath, StandardCharsets.UTF_8));
	}

	/**
	 * A version field that is not a number makes the file corrupt, so it is copied aside. The defaults are then saved over
	 * the stored file through the overlay, so its {@code settings} object is merged with the defaults' empty one and the
	 * stored {@code hud_scale} survives. The reset is therefore not a full reset (A9 finding F3 family); pinned as it is.
	 *
	 * @throws IOException if the test files cannot be written or read
	 */
	@Test
	void badVersionFieldIsBackedUpAndDefaultsMergedOverStoredFile() throws IOException {
		Path configPath = temporaryDirectory.resolve("config.json");
		String original = "{\"version\": \"one\", \"settings\": {\"hud_scale\": 2}}";
		Files.writeString(configPath, original, StandardCharsets.UTF_8);

		fascinatedManager(configPath).load();

		Assertions.assertEquals(original, Files.readString(temporaryDirectory.resolve("config.json.corrupt"), StandardCharsets.UTF_8));
		Assertions.assertEquals(JsonParser.parseString("{\"version\": 1, \"settings\": {\"hud_scale\": 2}}"),
				JsonParser.parseString(Files.readString(configPath, StandardCharsets.UTF_8)));
	}

	/**
	 * Bytes that are not UTF-8 raise an I/O error, which takes the same branch as corruption: the file is copied aside and
	 * the defaults are written. Its unknown keys are lost; the stored settings are not kept.
	 *
	 * @throws IOException if the test files cannot be written or read
	 */
	@Test
	void unreadableFileIsBackedUpAndDefaultsWritten() throws IOException {
		Path configPath = temporaryDirectory.resolve("config.json");
		byte[] original = {'{', '"', 'x', '"', ':', ' ', (byte) 0xFF, '}'};
		Files.write(configPath, original);

		fascinatedManager(configPath).load();

		Assertions.assertArrayEquals(original, Files.readAllBytes(temporaryDirectory.resolve("config.json.corrupt")));
		Assertions.assertEquals(readGolden("config_defaults.json"), Files.readString(configPath, StandardCharsets.UTF_8));
	}

	/**
	 * When the backup itself fails, loading stops with an error and the unreadable file is left as it is. Writing defaults
	 * over it would destroy the only copy of the user's settings (A9 finding F3).
	 *
	 * @throws IOException if the test files cannot be written or read
	 */
	@Test
	void unbackableFileIsNotOverwrittenAndLoadFails() throws IOException {
		Path configPath = temporaryDirectory.resolve("config.json");
		byte[] original = {'{', (byte) 0xFF, '}'};
		Files.write(configPath, original);
		Files.setPosixFilePermissions(temporaryDirectory, PosixFilePermissions.fromString("r-x------"));
		try {
			Assumptions.assumeFalse(Files.isWritable(temporaryDirectory), "a read-only directory needs a non-root user");
			ConfigManager<FascinatedConfig> manager = fascinatedManager(configPath);

			Assertions.assertThrows(IllegalStateException.class, manager::load);

			Assertions.assertArrayEquals(original, Files.readAllBytes(configPath));
		} finally {
			Files.setPosixFilePermissions(temporaryDirectory, PosixFilePermissions.fromString("rwx------"));
		}
	}

	/**
	 * An older file is loaded and saved again at the code version, and keys this build does not know are kept.
	 *
	 * @throws IOException if the test files cannot be written or read
	 */
	@Test
	void olderVersionIsSavedAgainAtCodeVersionKeepingUnknownKeys() throws IOException {
		Path configPath = temporaryDirectory.resolve("versioned.json");
		Files.writeString(configPath, "{\"version\": 1, \"label\": \"old\", \"future_key\": 5}", StandardCharsets.UTF_8);
		ConfigManager<VersionedConfig> manager = new ConfigManager<>(configPath, VersionedConfig.class, () -> new VersionedConfig("default"), Constants.GSON);

		manager.load();

		Assertions.assertEquals(new VersionedConfig("old"), manager.getCurrent());
		Assertions.assertEquals(JsonParser.parseString("{\"version\": 2, \"label\": \"old\", \"future_key\": 5}"),
				JsonParser.parseString(Files.readString(configPath, StandardCharsets.UTF_8)));
	}

	/**
	 * An active profile id that is not a UUID loads as no active profile. The stored id stays on disk until the next save,
	 * which removes it.
	 *
	 * @throws IOException if the test files cannot be written or read
	 */
	@Test
	void malformedActiveProfileIdLoadsAsNoneAndIsRemovedOnSave() throws IOException {
		Path configPath = temporaryDirectory.resolve("config.json");
		String original = "{\"active_profile_id\": \"not-a-uuid\", \"settings\": {}, \"version\": 1}";
		Files.writeString(configPath, original, StandardCharsets.UTF_8);
		ConfigManager<FascinatedConfig> manager = fascinatedManager(configPath);

		manager.load();

		Assertions.assertNull(manager.getCurrent().activeProfileId());
		Assertions.assertEquals(original, Files.readString(configPath, StandardCharsets.UTF_8));
		manager.save();
		Assertions.assertEquals(readGolden("config_defaults.json"), Files.readString(configPath, StandardCharsets.UTF_8));
	}

	/**
	 * When the save fails, {@code updateAndSave} puts the previous config back in memory and rethrows.
	 *
	 * @throws IOException if the test files cannot be written or read
	 */
	@Test
	void updateAndSaveRestoresPreviousConfigWhenSaveFails() throws IOException {
		Path directory = temporaryDirectory.resolve("config");
		Path configPath = directory.resolve("config.json");
		ConfigManager<FascinatedConfig> manager = fascinatedManager(configPath);
		manager.load();
		FascinatedConfig previous = manager.getCurrent();
		Files.delete(configPath);
		Files.delete(directory);
		Files.writeString(directory, "a regular file blocks the directory", StandardCharsets.UTF_8);
		FascinatedConfig replacement = new FascinatedConfig(PROFILE_ID, new JsonObject());

		Assertions.assertThrows(RuntimeException.class, () -> manager.updateAndSave(replacement));

		Assertions.assertSame(previous, manager.getCurrent());
	}
}

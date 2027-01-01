package cc.fascinated.fascinatedutils.systems.config.impl.profiles;

import cc.fascinated.fascinatedutils.Constants;
import cc.fascinated.fascinatedutils.common.setting.Setting;
import cc.fascinated.fascinatedutils.common.setting.impl.BooleanSetting;
import cc.fascinated.fascinatedutils.common.setting.impl.ColorSetting;
import cc.fascinated.fascinatedutils.common.setting.impl.EnumSetting;
import cc.fascinated.fascinatedutils.common.setting.impl.KeybindSetting;
import cc.fascinated.fascinatedutils.common.setting.impl.SliderSetting;
import cc.fascinated.fascinatedutils.common.color.SettingColor;
import cc.fascinated.fascinatedutils.systems.config.ConfigManager;
import cc.fascinated.fascinatedutils.systems.config.impl.config.FascinatedConfig;
import cc.fascinated.fascinatedutils.systems.modules.Module;
import cc.fascinated.fascinatedutils.systems.modules.ModuleRegistryHarness;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Pins the bytes of a profile file that holds every registered module: the defaults, a state where every setting differs
 * from its default, and a load of that golden state written back from the module objects. A renamed setting key, a
 * changed order or a changed number format fails the golden comparison. The modules are the real registry's, created
 * through {@link ModuleRegistryHarness}. Each test resets them to defaults first, because they are shared by the JVM.
 */
class ProfileGoldenBytesTest {
	private static final UUID PROFILE_ID = UUID.fromString("460863b5-00e6-4d98-9855-83bdd71ad3ff");
	private static final String PROFILE_NAME = "Golden";

	@TempDir
	Path temporaryDirectory;

	/**
	 * Reads a golden file from the test resources as text.
	 *
	 * @param name the file name below {@code fixtures/persistence/}
	 * @return the golden file content
	 * @throws IOException if the resource cannot be read
	 */
	private static String readGolden(String name) throws IOException {
		try (InputStream stream = ProfileGoldenBytesTest.class.getClassLoader().getResourceAsStream("fixtures/persistence/" + name)) {
			Assertions.assertNotNull(stream, "missing golden " + name);
			return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
		}
	}

	/**
	 * Builds a repository over a fresh profiles directory in the test's temporary directory.
	 *
	 * @param temporaryDirectory the directory that holds the config file
	 * @param profilesDirectory the directory that holds profile files
	 * @return the repository
	 * @throws IOException if the config cannot be written
	 */
	static ProfileRepository createRepository(Path temporaryDirectory, Path profilesDirectory) throws IOException {
		ConfigManager<FascinatedConfig> configManager = new ConfigManager<>(temporaryDirectory.resolve("config.json"), FascinatedConfig.class, FascinatedConfig::defaults, Constants.GSON);
		configManager.load();
		return new ProfileRepository(profilesDirectory, Constants.GSON, configManager);
	}

	/**
	 * Sets every module back to its default state, enabled flag and settings alike.
	 *
	 * @param modules the registered modules
	 */
	private static void resetModulesToDefaults(List<Module> modules) {
		for (Module module : modules) {
			module.resetToDefault();
		}
	}

	/**
	 * Moves a setting away from its default, so that a golden with it set differs from the defaults golden. Keybinds and
	 * bound settings are not stored and are left alone.
	 *
	 * @param setting the setting to change
	 */
	@SuppressWarnings({"unchecked", "rawtypes"})
	private static void changeFromDefault(Setting<?> setting) {
		if (setting instanceof KeybindSetting || setting.isBound()) {
			return;
		}
		if (setting instanceof BooleanSetting booleanSetting) {
			booleanSetting.setValue(!booleanSetting.getValue());
		} else if (setting instanceof EnumSetting enumSetting) {
			Enum<?> current = (Enum<?>) enumSetting.getValue();
			Enum<?>[] constants = current.getDeclaringClass().getEnumConstants();
			enumSetting.setValue(constants[(current.ordinal() + 1) % constants.length]);
		} else if (setting instanceof SliderSetting sliderSetting) {
			double current = ((Number) sliderSetting.getValue()).doubleValue();
			sliderSetting.setValue(current + 1);
			if (sliderSetting.isDefault()) {
				sliderSetting.setValue(current - 1);
			}
		} else if (setting instanceof ColorSetting colorSetting) {
			colorSetting.setValue(new SettingColor(12, 34, 56, 78, false));
		}
	}

	/**
	 * Writes the profile through the real write path and returns the file bytes as text.
	 *
	 * @param repository        the repository that writes the profile
	 * @param profile           the profile to write
	 * @param temporaryDirectory the directory that holds the config file
	 * @param profilesDirectory the directory that holds profile files
	 * @return the profile file content
	 * @throws IOException if the file cannot be read
	 */
	private static String writtenProfileText(ProfileRepository repository, Profile profile, Path profilesDirectory) throws IOException {
		repository.writeProfile(profile, profilesDirectory);
		return Files.readString(profile.resolveFilePath(profilesDirectory), StandardCharsets.UTF_8);
	}

	/**
	 * Every registered module at its default state is written as the defaults golden.
	 *
	 * @throws IOException if the test files cannot be read or written
	 */
	@Test
	void defaultModuleStatesMatchGoldenBytes() throws IOException {
		List<Module> modules = ModuleRegistryHarness.registeredModules();
		resetModulesToDefaults(modules);
		Path profilesDirectory = temporaryDirectory.resolve("profiles");
		ProfileRepository repository = createRepository(temporaryDirectory, profilesDirectory);
		Profile profile = new Profile(PROFILE_ID, PROFILE_NAME, 1, new JsonObject());

		repository.applyModuleStates(profile, modules);
		profile.setSettings(repository.overlayModuleStates(profile.getSettings(), modules));

		Assertions.assertEquals(readGolden("profile_modules_default.json"), writtenProfileText(repository, profile, profilesDirectory));
	}

	/**
	 * Every registered module with every stored setting moved away from its default is written as the non-default golden.
	 *
	 * @throws IOException if the test files cannot be read or written
	 */
	@Test
	void nonDefaultModuleStatesMatchGoldenBytes() throws IOException {
		List<Module> modules = ModuleRegistryHarness.registeredModules();
		resetModulesToDefaults(modules);
		for (Module module : modules) {
			module.getAllSettings().forEach(ProfileGoldenBytesTest::changeFromDefault);
			module.setEnabled(!module.isUserEnabled());
		}
		Path profilesDirectory = temporaryDirectory.resolve("profiles");
		ProfileRepository repository = createRepository(temporaryDirectory, profilesDirectory);
		Profile profile = new Profile(PROFILE_ID, PROFILE_NAME, 1, new JsonObject());
		profile.setSettings(repository.overlayModuleStates(new JsonObject(), modules));

		Assertions.assertEquals(readGolden("profile_modules_nondefault.json"), writtenProfileText(repository, profile, profilesDirectory));
	}

	/**
	 * The non-default golden loads into the module objects, and writing those objects back gives the golden bytes again.
	 *
	 * @throws IOException if the test files cannot be read or written
	 */
	@Test
	void nonDefaultGoldenLoadsIntoModulesAndWritesBackUnchanged() throws IOException {
		List<Module> modules = ModuleRegistryHarness.registeredModules();
		resetModulesToDefaults(modules);
		Path profilesDirectory = temporaryDirectory.resolve("profiles");
		ProfileRepository repository = createRepository(temporaryDirectory, profilesDirectory);
		String golden = readGolden("profile_modules_nondefault.json");
		Profile profile = Profile.defaults().deserialize(JsonParser.parseString(golden), Constants.GSON);

		repository.applyModuleStates(profile, modules);

		// Compared as text: Gson compares a stored float with a parsed decimal by double value, so 0.1f and 0.1 differ.
		Assertions.assertEquals(JsonParser.parseString(golden).getAsJsonObject().get("settings").toString(),
				repository.overlayModuleStates(new JsonObject(), modules).toString());
		profile.setSettings(repository.overlayModuleStates(profile.getSettings(), modules));
		Assertions.assertEquals(golden, writtenProfileText(repository, profile, profilesDirectory));
	}

	/**
	 * A profile missing its name, version and settings loads with the defaults "Profile", 1 and an empty settings object,
	 * and is written with those values filled in.
	 *
	 * @throws IOException if the test files cannot be read or written
	 */
	@Test
	void missingNameVersionAndSettingsAreFilledWithDefaults() throws IOException {
		Path profilesDirectory = temporaryDirectory.resolve("profiles");
		ProfileRepository repository = createRepository(temporaryDirectory, profilesDirectory);
		Profile profile = Profile.defaults().deserialize(JsonParser.parseString("{\"profile_id\": \"" + PROFILE_ID + "\"}"), Constants.GSON);

		Assertions.assertEquals("Profile", profile.getProfileName());
		Assertions.assertEquals(1, profile.getProfileVersion());
		Assertions.assertEquals(new JsonObject(), profile.getSettings());
		Assertions.assertEquals(
				JsonParser.parseString("{\"profile_id\": \"" + PROFILE_ID + "\", \"profile_name\": \"Profile\", \"profile_version\": 1, \"settings\": {}}"),
				JsonParser.parseString(writtenProfileText(repository, profile, profilesDirectory)));
	}

	/**
	 * A stored profile without a usable id cannot be listed. It is neither moved aside nor deleted, so it stays on disk.
	 *
	 * @throws IOException if the test files cannot be written
	 */
	@Test
	void profileWithoutIdIsLeftOnDiskAndNotListed() throws IOException {
		Path profilesDirectory = temporaryDirectory.resolve("profiles");
		Files.createDirectories(profilesDirectory);
		Path brokenFile = profilesDirectory.resolve("broken.json");
		Files.writeString(brokenFile, "{\"profile_name\": \"No id\", \"settings\": {}}", StandardCharsets.UTF_8);
		ProfileRepository repository = createRepository(temporaryDirectory, profilesDirectory);

		repository.refreshCache();

		Assertions.assertTrue(repository.listProfiles().isEmpty());
		Assertions.assertTrue(Files.exists(brokenFile));
		Assertions.assertFalse(Files.exists(profilesDirectory.resolve("broken.json.corrupt")));
	}

	/**
	 * When the active profile file exists but cannot be read, it is kept, and no replacement Default is created or made
	 * active in its place, so the user's profile is never hidden behind an empty one.
	 *
	 * @throws IOException if the test files cannot be written
	 */
	@Test
	void unreadableActiveProfileBlocksCreatingReplacementDefault() throws IOException {
		Path profilesDirectory = temporaryDirectory.resolve("profiles");
		UUID activeId = UUID.randomUUID();
		Path unreadableFile = profilesDirectory.resolve(activeId + ".json");
		Files.createDirectories(unreadableFile);
		ProfileRepository repository = createRepository(temporaryDirectory, profilesDirectory);
		repository.setActiveProfileId(activeId);

		repository.refreshCache();
		repository.ensureDefaultProfile();

		Assertions.assertTrue(repository.isActiveProfileUnloadable());
		Assertions.assertTrue(repository.listProfiles().isEmpty());
		Assertions.assertEquals(Optional.of(activeId), repository.getActiveProfileId());
		try (Stream<Path> entries = Files.list(profilesDirectory)) {
			Assertions.assertEquals(List.of(unreadableFile), entries.toList());
		}
	}

	/**
	 * A profile can be renamed to another capitalisation of its own name, but not to the name of a different profile.
	 *
	 * @throws IOException if the test files cannot be written
	 */
	@Test
	void caseOnlyRenameOfOwnNameIsAllowed() throws IOException {
		ProfileRepository repository = createRepository(temporaryDirectory, temporaryDirectory.resolve("profiles"));
		Profile alpha = repository.createProfile("Alpha");
		repository.createProfile("Beta");

		Assertions.assertFalse(repository.profileNameTakenByOtherProfile("ALPHA", alpha.getProfileId()));
		Assertions.assertTrue(repository.profileNameTakenByOtherProfile("beta", alpha.getProfileId()));
		Assertions.assertTrue(repository.renameProfile(alpha.getProfileId(), "ALPHA"));
		Assertions.assertEquals("ALPHA", alpha.getProfileName());
		Assertions.assertFalse(repository.renameProfile(alpha.getProfileId(), "beta"));
		Assertions.assertEquals("ALPHA", alpha.getProfileName());
	}

	/**
	 * A colour whose channel is not a number throws while it loads. Its setting keeps the default in memory, but the next
	 * save writes the stored value back unchanged, as it does for any value this build rejects.
	 *
	 * @throws IOException if the test files cannot be read or written
	 */
	@Test
	void unreadableColourIsKeptOnNextSave() throws IOException {
		List<Module> modules = ModuleRegistryHarness.registeredModules();
		resetModulesToDefaults(modules);
		ColorSetting colorSetting = null;
		Module colourOwner = null;
		for (Module module : modules) {
			for (Setting<?> setting : module.getAllSettings()) {
				if (colorSetting == null && setting instanceof ColorSetting candidate) {
					colorSetting = candidate;
					colourOwner = module;
				}
			}
		}
		Assertions.assertNotNull(colorSetting, "a registered module has a colour setting");
		JsonObject golden = JsonParser.parseString(readGolden("profile_modules_nondefault.json")).getAsJsonObject();
		JsonObject storedModule = golden.getAsJsonObject("settings").getAsJsonObject(colourOwner.getModuleKey());
		storedModule.getAsJsonObject("settings").add(colorSetting.getSettingKey(), JsonParser.parseString("{\"r\": \"red\", \"g\": 1, \"b\": 2, \"a\": 3, \"rainbow\": false}"));
		Profile profile = Profile.defaults().deserialize(golden, Constants.GSON);
		Path profilesDirectory = temporaryDirectory.resolve("profiles");
		ProfileRepository repository = createRepository(temporaryDirectory, profilesDirectory);

		repository.applyModuleStates(profile, modules);
		JsonElement savedColour = repository.overlayModuleStates(new JsonObject(), modules)
				.getAsJsonObject(colourOwner.getModuleKey()).getAsJsonObject("settings").get(colorSetting.getSettingKey());

		Assertions.assertEquals(JsonParser.parseString("{\"r\": \"red\", \"g\": 1, \"b\": 2, \"a\": 3, \"rainbow\": false}"), savedColour);
	}

	/**
	 * A module whose {@code lastUsed} is not a number does not stop its settings from loading. The stored settings are
	 * applied and written back by the next save; only the unreadable timestamp is replaced.
	 *
	 * @throws IOException if the test files cannot be read or written
	 */
	@Test
	void unreadableLastUsedKeepsModuleSettingsOnSave() throws IOException {
		List<Module> modules = ModuleRegistryHarness.registeredModules();
		resetModulesToDefaults(modules);
		JsonObject golden = JsonParser.parseString(readGolden("profile_modules_nondefault.json")).getAsJsonObject();
		String firstModuleKey = modules.getFirst().getModuleKey();
		golden.getAsJsonObject("settings").getAsJsonObject(firstModuleKey).addProperty("lastUsed", "soon");
		Profile profile = Profile.defaults().deserialize(golden, Constants.GSON);
		ProfileRepository repository = createRepository(temporaryDirectory, temporaryDirectory.resolve("profiles"));

		repository.applyModuleStates(profile, modules);
		JsonObject saved = repository.overlayModuleStates(new JsonObject(), modules);

		Assertions.assertEquals(golden.getAsJsonObject("settings").getAsJsonObject(firstModuleKey).get("settings"),
				saved.getAsJsonObject(firstModuleKey).get("settings"));
	}
}

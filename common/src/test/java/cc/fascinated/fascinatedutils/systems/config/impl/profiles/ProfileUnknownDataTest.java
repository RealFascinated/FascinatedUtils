package cc.fascinated.fascinatedutils.systems.config.impl.profiles;

import cc.fascinated.fascinatedutils.client.branding.ModUiTextures;
import cc.fascinated.fascinatedutils.Constants;
import cc.fascinated.fascinatedutils.common.color.SettingColor;
import cc.fascinated.fascinatedutils.common.setting.Setting;
import cc.fascinated.fascinatedutils.common.setting.impl.BooleanSetting;
import cc.fascinated.fascinatedutils.common.setting.impl.ColorSetting;
import cc.fascinated.fascinatedutils.common.setting.impl.EnumSetting;
import cc.fascinated.fascinatedutils.platform.environment.Translator;
import cc.fascinated.fascinatedutils.systems.config.ConfigManager;
import cc.fascinated.fascinatedutils.systems.config.impl.config.FascinatedConfig;
import cc.fascinated.fascinatedutils.systems.modules.Module;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleCategory;
import cc.fascinated.fascinatedutils.systems.modules.metadata.ModuleId;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Checks that saving a profile keeps data this build does not understand (D4 to D12, D16, D17). Each test drives the same
 * apply and overlay steps the profile repository runs on a profile switch or a module change, against files in a
 * temporary directory.
 */
class ProfileUnknownDataTest {
	private static final String FIRST_PROFILE_ID = "460863b5-00e6-4d98-9855-83bdd71ad3ff";
	private static final String SECOND_PROFILE_ID = "5b1d0c1e-7f3a-4c2b-9d8e-0a1b2c3d4e5f";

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
	 * Builds the JSON of a profile file.
	 *
	 * @param profileId      the profile's UUID text
	 * @param profileVersion the {@code profile_version} to write
	 * @param settingsJson   the JSON object stored under {@code settings}
	 * @return the profile file contents
	 */
	private static String profileJson(String profileId, int profileVersion, String settingsJson) {
		return "{\"profile_id\": \"" + profileId + "\", \"profile_name\": \"Test\", \"profile_version\": " + profileVersion + ", \"settings\": " + settingsJson + "}";
	}

	/**
	 * Writes a profile file and loads it the way the repository does on refresh.
	 *
	 * @param profilesDirectory the directory that holds profile files
	 * @param profileId         the profile's UUID text, which names the file
	 * @param json              the profile file contents
	 * @return the loaded profile
	 * @throws IOException if the file cannot be written
	 */
	private static Profile storeProfile(Path profilesDirectory, String profileId, String json) throws IOException {
		Files.createDirectories(profilesDirectory);
		Files.writeString(profilesDirectory.resolve(profileId + ".json"), json, StandardCharsets.UTF_8);
		return Profile.defaults().deserialize(JsonParser.parseString(json), Constants.GSON);
	}

	/**
	 * Reads a profile file back as a JSON object.
	 *
	 * @param profilesDirectory the directory that holds profile files
	 * @param profileId         the profile's UUID text
	 * @return the parsed file
	 * @throws IOException if the file cannot be read
	 */
	private static JsonObject readProfileFile(Path profilesDirectory, String profileId) throws IOException {
		return JsonParser.parseString(Files.readString(profilesDirectory.resolve(profileId + ".json"), StandardCharsets.UTF_8)).getAsJsonObject();
	}

	/**
	 * Reads the stored module states of a profile file.
	 *
	 * @param profilesDirectory the directory that holds profile files
	 * @param profileId         the profile's UUID text
	 * @return the {@code settings} object of the file
	 * @throws IOException if the file cannot be read
	 */
	private static JsonObject readStoredSettings(Path profilesDirectory, String profileId) throws IOException {
		return readProfileFile(profilesDirectory, profileId).getAsJsonObject("settings");
	}

	/**
	 * Creates a profile repository over a directory, with a config in the same temporary directory.
	 *
	 * @param profilesDirectory the directory that holds profile files
	 * @return the repository
	 * @throws Exception if the config cannot be loaded
	 */
	private ProfileRepository createRepository(Path profilesDirectory) throws Exception {
		ConfigManager<FascinatedConfig> configManager = new ConfigManager<>(temporaryDirectory.resolve("config.json"), FascinatedConfig.class, FascinatedConfig::defaults, Constants.GSON);
		configManager.load();
		return new ProfileRepository(profilesDirectory, Constants.GSON, configManager);
	}

	/**
	 * Overlays the known module state on a profile and writes it, as a module change does.
	 *
	 * @param repository        the repository that writes the profile
	 * @param profile           the profile being written
	 * @param profilesDirectory the directory that holds profile files
	 * @param modules           the modules this build knows
	 */
	private static void save(ProfileRepository repository, Profile profile, Path profilesDirectory, List<Module> modules) {
		profile.setSettings(repository.overlayModuleStates(profile.getSettings(), modules));
		repository.writeProfile(profile, profilesDirectory);
	}

	/**
	 * Applies a profile to the modules, then saves it, as a profile switch does.
	 *
	 * @param repository        the repository that applies and writes the profile
	 * @param profile           the profile to apply and save
	 * @param profilesDirectory the directory that holds profile files
	 * @param modules           the modules this build knows
	 */
	private static void applyAndSave(ProfileRepository repository, Profile profile, Path profilesDirectory, List<Module> modules) {
		repository.applyModuleStates(profile, modules);
		save(repository, profile, profilesDirectory, modules);
	}

	/**
	 * Builds a zoom module that knows the given settings.
	 *
	 * @param settings the settings the module knows, kept by the caller to read or change them
	 * @return the module
	 */
	private static Module zoomModule(Setting<?>... settings) {
		return new TestModule(ModuleId.ZOOM, settings);
	}

	/**
	 * Builds a boolean toggle that defaults to true.
	 *
	 * @param id the setting key
	 * @return the setting
	 */
	private static BooleanSetting toggle(String id) {
		return BooleanSetting.builder().id(id).defaultValue(true).build();
	}

	/**
	 * Builds an enum setting with a default of {@link TestMode#FIRST}.
	 *
	 * @return the setting
	 */
	private static EnumSetting<TestMode> modeSetting() {
		return EnumSetting.<TestMode>builder().id("mode").defaultValue(TestMode.FIRST).enumType(TestMode.class).build();
	}

	/**
	 * Builds a colour setting with the given default.
	 *
	 * @param id           the setting key
	 * @param defaultColor the default colour
	 * @return the setting
	 */
	private static ColorSetting colorSetting(String id, SettingColor defaultColor) {
		return ColorSetting.builder().id(id).defaultValue(defaultColor).build();
	}

	/**
	 * D4: a module key this build does not know is kept through a save and a profile switch.
	 *
	 * @throws Exception if the files cannot be written or read
	 */
	@Test
	void unknownModuleKeySurvivesSave() throws Exception {
		Path profilesDirectory = temporaryDirectory.resolve("profiles");
		String futureModule = "{\"enabled\": true, \"version\": 3, \"settings\": {\"x\": 1}}";
		Profile profile = storeProfile(profilesDirectory, FIRST_PROFILE_ID, profileJson(FIRST_PROFILE_ID, 1, "{\"zoom\": {\"enabled\": true, \"version\": 1, \"settings\": {\"toggle\": true}}, \"from_future\": " + futureModule + "}"));
		ProfileRepository repository = createRepository(profilesDirectory);

		applyAndSave(repository, profile, profilesDirectory, List.of(zoomModule(toggle("toggle"))));

		Assertions.assertEquals(JsonParser.parseString(futureModule), readStoredSettings(profilesDirectory, FIRST_PROFILE_ID).get("from_future"));
	}

	/**
	 * D5: a setting key this build does not know inside a known module is kept.
	 *
	 * @throws Exception if the files cannot be written or read
	 */
	@Test
	void unknownSettingInKnownModuleSurvivesSave() throws Exception {
		Path profilesDirectory = temporaryDirectory.resolve("profiles");
		Profile profile = storeProfile(profilesDirectory, FIRST_PROFILE_ID, profileJson(FIRST_PROFILE_ID, 1, "{\"zoom\": {\"enabled\": true, \"version\": 1, \"settings\": {\"toggle\": false, \"future_setting\": 3}}}"));
		ProfileRepository repository = createRepository(profilesDirectory);

		applyAndSave(repository, profile, profilesDirectory, List.of(zoomModule(toggle("toggle"))));

		JsonObject zoomSettings = readStoredSettings(profilesDirectory, FIRST_PROFILE_ID).getAsJsonObject("zoom").getAsJsonObject("settings");
		Assertions.assertEquals(3, zoomSettings.get("future_setting").getAsInt());
		Assertions.assertFalse(zoomSettings.get("toggle").getAsBoolean());
	}

	/**
	 * D6: sound and particle ids this build does not know keep their values through a save.
	 *
	 * @throws Exception if the files cannot be written or read
	 */
	@Test
	void unknownSoundAndParticleIdsSurviveSave() throws Exception {
		Path profilesDirectory = temporaryDirectory.resolve("profiles");
		String soundSettings = "{\"minecraft:entity.future_sound\": true, \"minecraft:particle.future\": false}";
		Profile profile = storeProfile(profilesDirectory, FIRST_PROFILE_ID, profileJson(FIRST_PROFILE_ID, 1, "{\"soundfilter\": {\"enabled\": true, \"version\": 1, \"settings\": " + soundSettings + "}}"));
		ProfileRepository repository = createRepository(profilesDirectory);
		BooleanSetting knownSound = BooleanSetting.builder().id("minecraft:entity.creeper.primed").defaultValue(false).build();

		applyAndSave(repository, profile, profilesDirectory, List.of(new TestModule(ModuleId.SOUND_FILTER, knownSound)));

		JsonObject storedSettings = readStoredSettings(profilesDirectory, FIRST_PROFILE_ID).getAsJsonObject("soundfilter").getAsJsonObject("settings");
		Assertions.assertTrue(storedSettings.get("minecraft:entity.future_sound").getAsBoolean());
		Assertions.assertFalse(storedSettings.get("minecraft:particle.future").getAsBoolean());
	}

	/**
	 * D7: panels and panel fields this build does not know are kept inside the HUD layout of a module.
	 *
	 * @throws Exception if the files cannot be written or read
	 */
	@Test
	void unknownPanelAndPanelFieldSurviveSave() throws Exception {
		Path profilesDirectory = temporaryDirectory.resolve("profiles");
		String hudPanels = "{\"fps\": {\"scale\": 1.0, \"future_field\": \"keep\"}, \"future_panel\": {\"x\": 4}}";
		Profile profile = storeProfile(profilesDirectory, FIRST_PROFILE_ID, profileJson(FIRST_PROFILE_ID, 1, "{\"zoom\": {\"enabled\": true, \"version\": 1, \"settings\": {\"toggle\": true}, \"hudPanels\": " + hudPanels + "}}"));
		ProfileRepository repository = createRepository(profilesDirectory);

		applyAndSave(repository, profile, profilesDirectory, List.of(zoomModule(toggle("toggle"))));

		JsonObject storedHudPanels = readStoredSettings(profilesDirectory, FIRST_PROFILE_ID).getAsJsonObject("zoom").getAsJsonObject("hudPanels");
		Assertions.assertEquals(JsonParser.parseString("{\"x\": 4}"), storedHudPanels.get("future_panel"));
		Assertions.assertEquals("keep", storedHudPanels.getAsJsonObject("fps").get("future_field").getAsString());
	}

	/**
	 * D8: an enum constant this build does not know is kept until the user picks a value.
	 *
	 * @throws Exception if the files cannot be written or read
	 */
	@Test
	void unknownEnumConstantIsKeptUntilUserPicksValue() throws Exception {
		Path profilesDirectory = temporaryDirectory.resolve("profiles");
		Profile profile = storeProfile(profilesDirectory, FIRST_PROFILE_ID, profileJson(FIRST_PROFILE_ID, 1, "{\"zoom\": {\"enabled\": true, \"version\": 1, \"settings\": {\"mode\": \"FUTURE_MODE\"}}}"));
		ProfileRepository repository = createRepository(profilesDirectory);
		EnumSetting<TestMode> mode = modeSetting();
		List<Module> modules = List.of(new TestModule(ModuleId.ZOOM, mode));

		applyAndSave(repository, profile, profilesDirectory, modules);
		Assertions.assertEquals(TestMode.FIRST, mode.getValue());
		Assertions.assertEquals("FUTURE_MODE", readStoredSettings(profilesDirectory, FIRST_PROFILE_ID).getAsJsonObject("zoom").getAsJsonObject("settings").get("mode").getAsString());

		mode.setValue(TestMode.SECOND);
		save(repository, profile, profilesDirectory, modules);
		Assertions.assertEquals("SECOND", readStoredSettings(profilesDirectory, FIRST_PROFILE_ID).getAsJsonObject("zoom").getAsJsonObject("settings").get("mode").getAsString());
	}

	/**
	 * D9: a value of the wrong JSON type is kept while the other settings of the module still load.
	 *
	 * @throws Exception if the files cannot be written or read
	 */
	@Test
	void wrongJsonTypeKeepsRawValueAndOthersLoad() throws Exception {
		Path profilesDirectory = temporaryDirectory.resolve("profiles");
		Profile profile = storeProfile(profilesDirectory, FIRST_PROFILE_ID, profileJson(FIRST_PROFILE_ID, 1, "{\"zoom\": {\"enabled\": true, \"version\": 1, \"settings\": {\"toggle\": \"maybe\", \"mode\": \"SECOND\"}}}"));
		ProfileRepository repository = createRepository(profilesDirectory);
		BooleanSetting toggle = toggle("toggle");
		EnumSetting<TestMode> mode = modeSetting();

		applyAndSave(repository, profile, profilesDirectory, List.of(new TestModule(ModuleId.ZOOM, toggle, mode)));

		Assertions.assertEquals(TestMode.SECOND, mode.getValue());
		Assertions.assertTrue(toggle.hasRejectedValue());
		Assertions.assertEquals("maybe", readStoredSettings(profilesDirectory, FIRST_PROFILE_ID).getAsJsonObject("zoom").getAsJsonObject("settings").get("toggle").getAsString());
	}

	/**
	 * D10: two profiles with different unknown keys do not share them when switching back and forth.
	 *
	 * @throws Exception if the files cannot be written or read
	 */
	@Test
	void unknownKeysDoNotLeakBetweenProfiles() throws Exception {
		Path profilesDirectory = temporaryDirectory.resolve("profiles");
		Profile first = storeProfile(profilesDirectory, FIRST_PROFILE_ID, profileJson(FIRST_PROFILE_ID, 1, "{\"zoom\": {\"enabled\": true, \"version\": 1, \"settings\": {\"toggle\": false, \"future_first\": 1}}}"));
		Profile second = storeProfile(profilesDirectory, SECOND_PROFILE_ID, profileJson(SECOND_PROFILE_ID, 1, "{\"zoom\": {\"enabled\": true, \"version\": 1, \"settings\": {\"toggle\": true, \"future_second\": 2}}}"));
		ProfileRepository repository = createRepository(profilesDirectory);
		BooleanSetting toggle = toggle("toggle");
		List<Module> modules = List.of(zoomModule(toggle));

		applyAndSave(repository, first, profilesDirectory, modules);
		applyAndSave(repository, second, profilesDirectory, modules);
		applyAndSave(repository, first, profilesDirectory, modules);

		JsonObject firstSettings = readStoredSettings(profilesDirectory, FIRST_PROFILE_ID).getAsJsonObject("zoom").getAsJsonObject("settings");
		JsonObject secondSettings = readStoredSettings(profilesDirectory, SECOND_PROFILE_ID).getAsJsonObject("zoom").getAsJsonObject("settings");
		Assertions.assertTrue(firstSettings.has("future_first"));
		Assertions.assertFalse(firstSettings.has("future_second"));
		Assertions.assertTrue(secondSettings.has("future_second"));
		Assertions.assertFalse(secondSettings.has("future_first"));
		Assertions.assertFalse(toggle.getValue());
	}

	/**
	 * D11: a module blob written by a newer module version is neither applied nor overwritten.
	 *
	 * @throws Exception if the files cannot be written or read
	 */
	@Test
	void newerModuleVersionBlobIsUnchanged() throws Exception {
		Path profilesDirectory = temporaryDirectory.resolve("profiles");
		String newerBlob = "{\"enabled\": false, \"version\": 2, \"settings\": {\"toggle\": false, \"future\": [1, 2]}}";
		Profile profile = storeProfile(profilesDirectory, FIRST_PROFILE_ID, profileJson(FIRST_PROFILE_ID, 1, "{\"zoom\": " + newerBlob + "}"));
		ProfileRepository repository = createRepository(profilesDirectory);
		BooleanSetting toggle = toggle("toggle");

		applyAndSave(repository, profile, profilesDirectory, List.of(zoomModule(toggle)));

		Assertions.assertTrue(toggle.getValue());
		Assertions.assertEquals(JsonParser.parseString(newerBlob), readStoredSettings(profilesDirectory, FIRST_PROFILE_ID).get("zoom"));
	}

	/**
	 * D12: a profile with a newer {@code profile_version} is listed but neither applied nor written.
	 *
	 * @throws Exception if the files cannot be written or read
	 */
	@Test
	void newerProfileVersionIsListedButNotAppliedOrSaved() throws Exception {
		Path profilesDirectory = temporaryDirectory.resolve("profiles");
		String json = profileJson(FIRST_PROFILE_ID, 2, "{\"zoom\": {\"enabled\": true, \"version\": 1, \"settings\": {\"toggle\": false}}}");
		Profile profile = storeProfile(profilesDirectory, FIRST_PROFILE_ID, json);
		ProfileRepository repository = createRepository(profilesDirectory);
		BooleanSetting toggle = toggle("toggle");
		List<Module> modules = List.of(zoomModule(toggle));

		repository.refreshCache();
		Assertions.assertEquals(1, repository.listProfiles().size());
		repository.applyModuleStates(profile, modules);
		Assertions.assertTrue(toggle.getValue());

		profile.setProfileName("Renamed");
		repository.writeProfile(profile, profilesDirectory);
		Assertions.assertEquals(json, Files.readString(profilesDirectory.resolve(FIRST_PROFILE_ID + ".json"), StandardCharsets.UTF_8));
	}

	/**
	 * D16: a module and a sound that one build lacks survive a round trip through that build.
	 *
	 * @throws Exception if the files cannot be written or read
	 */
	@Test
	void settingsMissingFromOneRegistrySurviveRoundTrip() throws Exception {
		Path profilesDirectory = temporaryDirectory.resolve("profiles");
		Profile profile = storeProfile(profilesDirectory, FIRST_PROFILE_ID, profileJson(FIRST_PROFILE_ID, 1, "{}"));
		ProfileRepository repository = createRepository(profilesDirectory);

		BooleanSetting zoomToggle = toggle("toggle");
		BooleanSetting soundToggle = BooleanSetting.builder().id("minecraft:entity.creeper.primed").defaultValue(false).build();
		List<Module> registryA = List.of(zoomModule(zoomToggle), new TestModule(ModuleId.SOUND_FILTER, soundToggle));
		zoomToggle.setValue(false);
		soundToggle.setValue(true);
		save(repository, profile, profilesDirectory, registryA);

		BooleanSetting soundToggleInB = BooleanSetting.builder().id("minecraft:entity.creeper.primed").defaultValue(false).build();
		List<Module> registryB = List.of(new TestModule(ModuleId.SOUND_FILTER, soundToggleInB));
		applyAndSave(repository, profile, profilesDirectory, registryB);

		BooleanSetting zoomToggleAgain = toggle("toggle");
		BooleanSetting soundToggleAgain = BooleanSetting.builder().id("minecraft:entity.creeper.primed").defaultValue(false).build();
		List<Module> registryAAgain = List.of(zoomModule(zoomToggleAgain), new TestModule(ModuleId.SOUND_FILTER, soundToggleAgain));
		applyAndSave(repository, profile, profilesDirectory, registryAAgain);

		Assertions.assertFalse(zoomToggleAgain.getValue());
		Assertions.assertTrue(soundToggleAgain.getValue());
	}

	/**
	 * D17: colour settings keep their values across a restart.
	 *
	 * @throws Exception if the files cannot be written or read
	 */
	@Test
	void colourSettingsSurviveRestart() throws Exception {
		Path profilesDirectory = temporaryDirectory.resolve("profiles");
		Profile profile = storeProfile(profilesDirectory, FIRST_PROFILE_ID, profileJson(FIRST_PROFILE_ID, 1, "{}"));
		ProfileRepository repository = createRepository(profilesDirectory);
		ColorSetting deathColor = colorSetting("death_color", new SettingColor(255, 50, 50, 255));
		ColorSetting outlineColor = colorSetting("outline_color", new SettingColor(255, 255, 255, 255));
		ColorSetting blockColor = colorSetting("block_color", new SettingColor(255, 255, 255, 80));
		SettingColor expectedDeath = new SettingColor(12, 34, 56, 78);
		SettingColor expectedOutline = new SettingColor(90, 80, 70, 60);
		SettingColor expectedBlock = new SettingColor(1, 2, 3, 4);
		deathColor.setValue(expectedDeath);
		outlineColor.setValue(expectedOutline);
		blockColor.setValue(expectedBlock);
		save(repository, profile, profilesDirectory, List.of(new TestModule(ModuleId.WAYPOINTS, deathColor), new TestModule(ModuleId.BLOCK_OUTLINE, outlineColor, blockColor)));

		ColorSetting restoredDeath = colorSetting("death_color", new SettingColor(255, 50, 50, 255));
		ColorSetting restoredOutline = colorSetting("outline_color", new SettingColor(255, 255, 255, 255));
		ColorSetting restoredBlock = colorSetting("block_color", new SettingColor(255, 255, 255, 80));
		Profile reloaded = Profile.defaults().deserialize(readProfileFile(profilesDirectory, FIRST_PROFILE_ID), Constants.GSON);
		repository.applyModuleStates(reloaded, List.of(new TestModule(ModuleId.WAYPOINTS, restoredDeath), new TestModule(ModuleId.BLOCK_OUTLINE, restoredOutline, restoredBlock)));

		Assertions.assertEquals(expectedDeath.toJson(), restoredDeath.getValue().toJson());
		Assertions.assertEquals(expectedOutline.toJson(), restoredOutline.getValue().toJson());
		Assertions.assertEquals(expectedBlock.toJson(), restoredBlock.getValue().toJson());
	}

	/**
	 * Test enum for enum settings.
	 */
	enum TestMode {
		FIRST,
		SECOND
	}

	/**
	 * A module with a fixed set of settings, so each test decides which settings this build knows.
	 */
	static final class TestModule extends Module {
		/**
		 * Creates a module that knows the given settings.
		 *
		 * @param moduleId the id the module is stored under
		 * @param settings the settings the module knows, in registration order
		 */
		TestModule(ModuleId moduleId, Setting<?>... settings) {
			super(new TestTranslator(), moduleId, ModUiTextures.SETTINGS, ModuleCategory.GENERAL);
			for (Setting<?> setting : settings) {
				addSetting(setting);
			}
		}
	}

	/**
	 * Translator that returns keys unchanged; the persistence code never displays text.
	 */
	static final class TestTranslator implements Translator {
		@Override
		public String translate(String key, Object... arguments) {
			return key;
		}

		@Override
		public boolean has(String key) {
			return false;
		}

		@Override
		public int generation() {
			return 0;
		}

		@Override
		public String language() {
			return "en_us";
		}
	}
}

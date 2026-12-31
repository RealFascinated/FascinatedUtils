package cc.fascinated.fascinatedutils.systems.modules.metadata;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Pins the persisted module and HUD panel ids. A changed id would silently reset that module's settings, so the module keys
 * are checked against golden values, and the HUD panel ids are read from the {@code super(...)} literal of each panel class.
 */
class ModuleIdGoldenTest {
	private static final Path SOURCE_ROOT_RELATIVE = Path.of("src", "main", "java", "cc", "fascinated", "fascinatedutils");

	/** Expected persisted key per module. */
	private static final Set<String> MODULE_KEYS = Set.of(
			"armor",
			"blockoutline",
			"blur",
			"bossbar",
			"chat",
			"clockwidget",
			"containerpreview",
			"coordinateswidget",
			"cpswidget",
			"dayscounterwidget",
			"fogcustomizer",
			"fpswidget",
			"freelook",
			"fullbright",
			"hurtcam",
			"hypixel",
			"inventorytweaks",
			"itemtooltip",
			"mcutils",
			"memorywidget",
			"movement",
			"music",
			"particlefilter",
			"pingwidget",
			"reachwidget",
			"scoreboard",
			"soundfilter",
			"speedwidget",
			"statuseffects",
			"systemcpuusagewidget",
			"tab",
			"timechanger",
			"titles",
			"tpswidget",
			"vibrancy",
			"wawlawidget",
			"waypoints",
			"worldsize",
			"zoom"
	);

	/** Expected HUD panel ids. */
	private static final Set<String> PANEL_IDS = Set.of(
			"armor_hud",
			"bossbar",
			"clock",
			"coordinates",
			"cps",
			"days",
			"fps",
			"mcutils",
			"movement",
			"ping",
			"process_memory",
			"reach",
			"scoreboard",
			"speed",
			"status_effects",
			"system_cpu",
			"tps",
			"wawla"
	);

	private static final Pattern PANEL_SUPER_ID = Pattern.compile("super\\(\\w+, \\w+, \"([^\"]+)\"");

	@Test
	void moduleIdKeysMatchGolden() {
		Assertions.assertEquals(39, MODULE_KEYS.size());
		List<String> enumKeys = Arrays.stream(ModuleId.values()).map(ModuleId::getKey).toList();
		Assertions.assertEquals(enumKeys.size(), new HashSet<>(enumKeys).size(), "Duplicate module id key in ModuleId");
		Assertions.assertEquals(MODULE_KEYS, new HashSet<>(enumKeys));
	}

	@Test
	void panelIdsMatchGolden() throws IOException {
		Path sourceRoot = findSourceRoot();
		Set<String> foundPanelIds = new HashSet<>();
		try (Stream<Path> files = Files.walk(sourceRoot)) {
			for (Path file : files.filter((candidate) -> candidate.getFileName().toString().endsWith("HudPanel.java")).toList()) {
				Matcher matcher = PANEL_SUPER_ID.matcher(Files.readString(file, StandardCharsets.UTF_8));
				if (matcher.find()) {
					foundPanelIds.add(matcher.group(1));
				}
			}
		}
		Assertions.assertEquals(18, PANEL_IDS.size());
		Assertions.assertEquals(PANEL_IDS, foundPanelIds);
	}

	/**
	 * Locates the main source root by walking up from the test working directory.
	 *
	 * @return the directory that contains the mod's main sources
	 */
	private static Path findSourceRoot() {
		Path directory = Path.of("").toAbsolutePath();
		while (directory != null) {
			Path candidate = directory.resolve(SOURCE_ROOT_RELATIVE);
			if (Files.isDirectory(candidate)) {
				return candidate;
			}
			directory = directory.getParent();
		}
		throw new IllegalStateException("Main sources not found above " + Path.of("").toAbsolutePath());
	}
}

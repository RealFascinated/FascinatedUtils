package cc.fascinated.fascinatedutils.systems.modules;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Pins the persisted module and HUD panel ids. Modules cannot be constructed in a unit test (they need a running client),
 * so the ids are read from the {@code super(...)} literal of each class; a changed id would silently reset that module's settings.
 */
class ModuleIdGoldenTest {
	private static final Path SOURCE_ROOT_RELATIVE = Path.of("src", "main", "java", "cc", "fascinated", "fascinatedutils");

	/** Expected id per module class, as derived before explicit ids were introduced. */
	private static final Map<String, String> MODULE_IDS = Map.ofEntries(
			Map.entry("ArmorModule", "armor"),
			Map.entry("BlockOutlineModule", "blockoutline"),
			Map.entry("BlurModule", "blur"),
			Map.entry("BossbarModule", "bossbar"),
			Map.entry("ChatModule", "chat"),
			Map.entry("ClockWidget", "clockwidget"),
			Map.entry("ContainerPreviewModule", "containerpreview"),
			Map.entry("CoordinatesWidget", "coordinateswidget"),
			Map.entry("CpsWidget", "cpswidget"),
			Map.entry("DaysCounterWidget", "dayscounterwidget"),
			Map.entry("FogCustomizerModule", "fogcustomizer"),
			Map.entry("FpsWidget", "fpswidget"),
			Map.entry("FreelookModule", "freelook"),
			Map.entry("FullbrightModule", "fullbright"),
			Map.entry("HurtcamModule", "hurtcam"),
			Map.entry("HypixelModule", "hypixel"),
			Map.entry("InventoryTweaksModule", "inventorytweaks"),
			Map.entry("ItemTooltipModule", "itemtooltip"),
			Map.entry("McUtilsModule", "mcutils"),
			Map.entry("MemoryWidget", "memorywidget"),
			Map.entry("MovementModule", "movement"),
			Map.entry("MusicModule", "music"),
			Map.entry("ParticleFilterModule", "particlefilter"),
			Map.entry("PingWidget", "pingwidget"),
			Map.entry("ReachWidget", "reachwidget"),
			Map.entry("ScoreboardModule", "scoreboard"),
			Map.entry("SoundFilterModule", "soundfilter"),
			Map.entry("SpeedWidget", "speedwidget"),
			Map.entry("StatusEffectsModule", "statuseffects"),
			Map.entry("SystemCpuUsageWidget", "systemcpuusagewidget"),
			Map.entry("TabModule", "tab"),
			Map.entry("TimeChangerModule", "timechanger"),
			Map.entry("TitlesModule", "titles"),
			Map.entry("TpsWidget", "tpswidget"),
			Map.entry("VibrancyModule", "vibrancy"),
			Map.entry("WawlaWidget", "wawlawidget"),
			Map.entry("WaypointsModule", "waypoints"),
			Map.entry("WorldSizeModule", "worldsize"),
			Map.entry("ZoomModule", "zoom")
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

	private static final Pattern MODULE_SUPER_ID = Pattern.compile("super\\(\"([^\"]+)\"");
	private static final Pattern PANEL_SUPER_ID = Pattern.compile("super\\(\\w+, \"([^\"]+)\"");

	@Test
	void moduleIdsMatchGolden() throws IOException {
		Path sourceRoot = findSourceRoot();
		Assertions.assertEquals(39, MODULE_IDS.size());
		for (Map.Entry<String, String> expected : MODULE_IDS.entrySet()) {
			Path sourceFile = findSourceFile(sourceRoot, expected.getKey() + ".java");
			Matcher matcher = MODULE_SUPER_ID.matcher(Files.readString(sourceFile, StandardCharsets.UTF_8));
			Assertions.assertTrue(matcher.find(), "No super id in " + expected.getKey());
			Assertions.assertEquals(expected.getValue(), matcher.group(1), expected.getKey());
		}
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

	/**
	 * Finds the single source file with the given name under the source root.
	 *
	 * @param sourceRoot the main source root
	 * @param fileName the file name to find
	 * @return the matching file
	 * @throws IOException when the tree cannot be walked
	 */
	private static Path findSourceFile(Path sourceRoot, String fileName) throws IOException {
		try (Stream<Path> files = Files.walk(sourceRoot)) {
			List<Path> matches = files.filter((candidate) -> candidate.getFileName().toString().equals(fileName)).toList();
			Assertions.assertEquals(1, matches.size(), fileName);
			return matches.get(0);
		}
	}
}

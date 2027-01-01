package cc.fascinated.fascinatedutils.systems.config.io;

import cc.fascinated.fascinatedutils.Constants;
import cc.fascinated.fascinatedutils.debug.perf.PerfMode;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Pins the current behaviour of {@link AtomicFiles}, the single write and quarantine primitive behind every mod-owned
 * file. Each test works in a temporary directory.
 */
class AtomicFilesTest {
	@TempDir
	Path temporaryDirectory;

	/**
	 * The string and JSON overloads write the same bytes, because the JSON overload streams what {@code gson.toJson} builds.
	 *
	 * @throws IOException if the test files cannot be written or read
	 */
	@Test
	void stringAndJsonOverloadsWriteIdenticalBytes() throws IOException {
		JsonObject json = new JsonObject();
		json.addProperty("name", "value");
		json.addProperty("count", 3);
		Path stringTarget = temporaryDirectory.resolve("string.json");
		Path jsonTarget = temporaryDirectory.resolve("json.json");

		AtomicFiles.INSTANCE.writeAtomically(stringTarget, Constants.GSON.toJson(json));
		AtomicFiles.INSTANCE.writeAtomically(jsonTarget, json, Constants.GSON);

		Assertions.assertArrayEquals(Files.readAllBytes(stringTarget), Files.readAllBytes(jsonTarget));
		Assertions.assertEquals("{\n  \"name\": \"value\",\n  \"count\": 3\n}", Files.readString(jsonTarget, StandardCharsets.UTF_8));
	}

	/**
	 * A write creates any missing parent directories.
	 *
	 * @throws IOException if the test files cannot be written or read
	 */
	@Test
	void writeCreatesMissingParentDirectories() throws IOException {
		Path target = temporaryDirectory.resolve("nested/deeper/file.txt");

		AtomicFiles.INSTANCE.writeAtomically(target, "content");

		Assertions.assertEquals("content", Files.readString(target, StandardCharsets.UTF_8));
	}

	/**
	 * A {@code .tmp} sibling left by an earlier crash is not used by the next write, so it cannot collide with the write
	 * or be overwritten by it. Each write gets its own temporary file, which is removed once it is moved into place.
	 *
	 * @throws IOException if the test files cannot be written or read
	 */
	@Test
	void staleTemporaryFileIsLeftAloneAndWriteSucceeds() throws IOException {
		Path target = temporaryDirectory.resolve("state.json");
		Path staleTemporary = temporaryDirectory.resolve("state.json.tmp");
		Files.writeString(staleTemporary, "stale leftovers", StandardCharsets.UTF_8);

		AtomicFiles.INSTANCE.writeAtomically(target, "fresh");

		Assertions.assertEquals("fresh", Files.readString(target, StandardCharsets.UTF_8));
		Assertions.assertEquals("stale leftovers", Files.readString(staleTemporary, StandardCharsets.UTF_8));
		try (Stream<Path> entries = Files.list(temporaryDirectory)) {
			Assertions.assertEquals(2, entries.count());
		}
	}

	/**
	 * An existing target is replaced in full.
	 *
	 * @throws IOException if the test files cannot be written or read
	 */
	@Test
	void writeReplacesExistingTarget() throws IOException {
		Path target = temporaryDirectory.resolve("state.txt");
		Files.writeString(target, "a much longer previous value", StandardCharsets.UTF_8);

		AtomicFiles.INSTANCE.writeAtomically(target, "short");

		Assertions.assertEquals("short", Files.readString(target, StandardCharsets.UTF_8));
	}

	/**
	 * A world perf scenario writes nothing, so a scenario never touches the user's files. The target and temporary file
	 * are both left absent.
	 *
	 * @throws IOException if the test files cannot be checked
	 */
	@Test
	void worldScenarioWritesNothing() throws IOException {
		Path target = temporaryDirectory.resolve("state.txt");
		System.setProperty(PerfMode.WORLD_PROPERTY, "true");
		try {
			AtomicFiles.INSTANCE.writeAtomically(target, "never written");
		} finally {
			System.clearProperty(PerfMode.WORLD_PROPERTY);
		}

		Assertions.assertFalse(Files.exists(target));
		Assertions.assertFalse(Files.exists(temporaryDirectory.resolve("state.txt.tmp")));
	}

	/**
	 * Copy-quarantine leaves the original in place and writes a {@code .corrupt} sibling with the same bytes.
	 *
	 * @throws IOException if the test files cannot be written or read
	 */
	@Test
	void quarantineByCopyKeepsOriginal() throws IOException {
		Path file = temporaryDirectory.resolve("config.json");
		Files.writeString(file, "broken", StandardCharsets.UTF_8);

		Path corruptPath = AtomicFiles.INSTANCE.quarantine(file, true);

		Assertions.assertEquals(temporaryDirectory.resolve("config.json.corrupt"), corruptPath);
		Assertions.assertEquals("broken", Files.readString(corruptPath, StandardCharsets.UTF_8));
		Assertions.assertEquals("broken", Files.readString(file, StandardCharsets.UTF_8));
	}

	/**
	 * Move-quarantine removes the original and leaves its bytes in the {@code .corrupt} sibling.
	 *
	 * @throws IOException if the test files cannot be written or read
	 */
	@Test
	void quarantineByMoveRemovesOriginal() throws IOException {
		Path file = temporaryDirectory.resolve("profile.json");
		Files.writeString(file, "broken", StandardCharsets.UTF_8);

		Path corruptPath = AtomicFiles.INSTANCE.quarantine(file, false);

		Assertions.assertEquals("broken", Files.readString(corruptPath, StandardCharsets.UTF_8));
		Assertions.assertFalse(Files.exists(file));
	}

	/**
	 * A second quarantine takes the next free {@code .corrupt} slot, so the first backup is never replaced.
	 *
	 * @throws IOException if the test files cannot be written or read
	 */
	@Test
	void secondQuarantineKeepsFirstBackup() throws IOException {
		Path file = temporaryDirectory.resolve("config.json");
		Files.writeString(file, "first corruption", StandardCharsets.UTF_8);
		AtomicFiles.INSTANCE.quarantine(file, true);
		Files.writeString(file, "second corruption", StandardCharsets.UTF_8);

		Path secondBackup = AtomicFiles.INSTANCE.quarantine(file, true);

		Assertions.assertEquals(temporaryDirectory.resolve("config.json.corrupt.1"), secondBackup);
		Assertions.assertEquals("first corruption", Files.readString(temporaryDirectory.resolve("config.json.corrupt"), StandardCharsets.UTF_8));
		Assertions.assertEquals("second corruption", Files.readString(secondBackup, StandardCharsets.UTF_8));
	}
}

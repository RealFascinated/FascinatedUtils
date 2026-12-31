package cc.fascinated.fascinatedutils.systems.config.io;

import cc.fascinated.fascinatedutils.Constants;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Pins the merge rules of {@link JsonOverlay}, which decide what a save keeps from the stored file and what it replaces.
 */
class JsonOverlayTest {
	@TempDir
	Path temporaryDirectory;

	/**
	 * Keys that exist only in the stored object survive the merge, including inside nested objects.
	 */
	@Test
	void nestedObjectsMergeKeyByKey() {
		JsonObject base = JsonParser.parseString("{\"settings\": {\"kept\": 1, \"changed\": 2}, \"unknown\": true}").getAsJsonObject();
		JsonObject known = JsonParser.parseString("{\"settings\": {\"changed\": 3, \"added\": 4}}").getAsJsonObject();

		JsonObject merged = JsonOverlay.INSTANCE.overlay(base, known);

		Assertions.assertEquals(JsonParser.parseString("{\"settings\": {\"kept\": 1, \"changed\": 3, \"added\": 4}, \"unknown\": true}"), merged);
	}

	/**
	 * A known JSON null removes the stored key, so a cleared value is not restored from disk.
	 */
	@Test
	void knownNullRemovesStoredKey() {
		JsonObject base = JsonParser.parseString("{\"active_profile_id\": \"abc\", \"version\": 1}").getAsJsonObject();
		JsonObject known = new JsonObject();
		known.add("active_profile_id", JsonNull.INSTANCE);

		JsonObject merged = JsonOverlay.INSTANCE.overlay(base, known);

		Assertions.assertFalse(merged.has("active_profile_id"));
		Assertions.assertEquals(1, merged.get("version").getAsInt());
	}

	/**
	 * Arrays are replaced as a whole, never merged element by element.
	 */
	@Test
	void arraysAreReplacedNotMerged() {
		JsonObject base = JsonParser.parseString("{\"list\": [1, 2, 3]}").getAsJsonObject();
		JsonObject known = JsonParser.parseString("{\"list\": [9]}").getAsJsonObject();

		JsonObject merged = JsonOverlay.INSTANCE.overlay(base, known);

		Assertions.assertEquals(JsonParser.parseString("[9]"), merged.get("list"));
	}

	/**
	 * A known object over a stored non-object value replaces that value.
	 */
	@Test
	void knownObjectReplacesStoredScalar() {
		JsonObject base = JsonParser.parseString("{\"value\": 1}").getAsJsonObject();
		JsonObject known = JsonParser.parseString("{\"value\": {\"nested\": true}}").getAsJsonObject();

		JsonObject merged = JsonOverlay.INSTANCE.overlay(base, known);

		Assertions.assertEquals(JsonParser.parseString("{\"nested\": true}"), merged.get("value"));
	}

	/**
	 * Stored keys keep their position and keys new to the file are appended after them.
	 */
	@Test
	void storedKeyOrderIsKeptAndNewKeysAreAppended() {
		JsonObject base = JsonParser.parseString("{\"b\": 1, \"a\": 2}").getAsJsonObject();
		JsonObject known = JsonParser.parseString("{\"a\": 5, \"c\": 6}").getAsJsonObject();

		JsonObject merged = JsonOverlay.INSTANCE.overlay(base, known);

		Assertions.assertEquals("{\"b\":1,\"a\":5,\"c\":6}", merged.toString());
	}

	/**
	 * The merge returns a copy: neither argument is changed.
	 */
	@Test
	void overlayDoesNotModifyArguments() {
		JsonObject base = JsonParser.parseString("{\"a\": {\"x\": 1}}").getAsJsonObject();
		JsonObject known = JsonParser.parseString("{\"a\": {\"y\": 2}}").getAsJsonObject();

		JsonOverlay.INSTANCE.overlay(base, known);

		Assertions.assertEquals("{\"a\":{\"x\":1}}", base.toString());
		Assertions.assertEquals("{\"a\":{\"y\":2}}", known.toString());
	}

	/**
	 * A missing stored file reads as an empty object.
	 */
	@Test
	void missingStoredFileReadsAsEmptyObject() {
		JsonObject stored = JsonOverlay.INSTANCE.readStored(temporaryDirectory.resolve("missing.json"));

		Assertions.assertEquals(new JsonObject(), stored);
	}

	/**
	 * Unparsable text and a top-level value that is not an object both read as an empty object.
	 *
	 * @throws IOException if the test files cannot be written
	 */
	@Test
	void corruptOrNonObjectStoredFileReadsAsEmptyObject() throws IOException {
		Path corruptFile = temporaryDirectory.resolve("corrupt.json");
		Path arrayFile = temporaryDirectory.resolve("array.json");
		Files.writeString(corruptFile, "{not json", StandardCharsets.UTF_8);
		Files.writeString(arrayFile, "[1, 2]", StandardCharsets.UTF_8);

		Assertions.assertEquals(new JsonObject(), JsonOverlay.INSTANCE.readStored(corruptFile));
		Assertions.assertEquals(new JsonObject(), JsonOverlay.INSTANCE.readStored(arrayFile));
	}

	/**
	 * An unknown key whose stored value is JSON null survives the merge in memory, but Gson omits nulls, so it is gone
	 * from the bytes that a save writes. This pins that drop.
	 *
	 * @throws IOException if the test files cannot be written or read
	 */
	@Test
	void unknownNullIsDroppedOnWrite() throws IOException {
		JsonObject base = JsonParser.parseString("{\"unknown\": null, \"known\": 1}").getAsJsonObject();
		JsonObject merged = JsonOverlay.INSTANCE.overlay(base, new JsonObject());
		Path target = temporaryDirectory.resolve("out.json");

		AtomicFiles.INSTANCE.writeAtomically(target, merged, Constants.GSON);

		Assertions.assertEquals("{\n  \"known\": 1\n}", Files.readString(target, StandardCharsets.UTF_8));
	}
}

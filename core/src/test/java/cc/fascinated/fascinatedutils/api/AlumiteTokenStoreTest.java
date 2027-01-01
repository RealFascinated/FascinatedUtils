package cc.fascinated.fascinatedutils.api;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Pins the current on-disk format and failure handling of {@link AlumiteTokenStore}: three newline-separated fields plus
 * an optional retry id on a fourth line, no trailing newline, the account key mapped to a file name, and a session with
 * any blank required field treated as absent.
 */
class AlumiteTokenStoreTest {
	private static final String ACCOUNT_KEY = "fake:player/uuid";
	private static final String ACCOUNT_FILE_NAME = "fake_player_uuid";
	private static final String EXPIRY = "2099-01-01T00:00:00Z";

	@TempDir
	Path temporaryDirectory;

	/**
	 * Builds a store over the temporary data directory.
	 *
	 * @return the token store
	 */
	private AlumiteTokenStore createStore() {
		return new AlumiteTokenStore(temporaryDirectory);
	}

	/**
	 * Resolves the session file the store uses for the test account.
	 *
	 * @return the session file path
	 */
	private Path sessionFile() {
		return temporaryDirectory.resolve("alumite_sessions").resolve(ACCOUNT_FILE_NAME);
	}

	/**
	 * Writes a session file with the given raw content.
	 *
	 * @param content the raw file content
	 * @throws IOException if the file cannot be written
	 */
	private void writeSessionFile(String content) throws IOException {
		Files.createDirectories(sessionFile().getParent());
		Files.writeString(sessionFile(), content, StandardCharsets.UTF_8);
	}

	/**
	 * A missing session file loads as no session.
	 */
	@Test
	void missingSessionLoadsAsNull() {
		Assertions.assertNull(createStore().load(ACCOUNT_KEY));
	}

	/**
	 * A saved session is three lines joined by {@code \n} with no trailing newline, and it loads back field by field.
	 *
	 * @throws IOException if the test files cannot be read
	 */
	@Test
	void savedSessionUsesThreeLinesWithoutTrailingNewline() throws IOException {
		AlumiteTokenStore store = createStore();

		store.save(ACCOUNT_KEY, "refresh", "access", EXPIRY);

		Assertions.assertEquals("refresh\naccess\n" + EXPIRY, Files.readString(sessionFile(), StandardCharsets.UTF_8));
		Assertions.assertEquals(new AlumiteTokenStore.StoredSession("refresh", "access", EXPIRY, null), store.load(ACCOUNT_KEY));
	}

	/**
	 * Null access token and expiry are written as empty lines, and such a session loads as no session at all. A refresh
	 * token saved without an access token therefore cannot be resumed from disk.
	 *
	 * @throws IOException if the test files cannot be read
	 */
	@Test
	void nullAccessFieldsAreWrittenEmptyAndLoadAsNoSession() throws IOException {
		AlumiteTokenStore store = createStore();

		store.save(ACCOUNT_KEY, "refresh", null, null);

		Assertions.assertEquals("refresh\n\n", Files.readString(sessionFile(), StandardCharsets.UTF_8));
		Assertions.assertNull(store.load(ACCOUNT_KEY));
	}

	/**
	 * A blank field anywhere in the file makes the whole session absent, even when the others are present.
	 *
	 * @throws IOException if the test files cannot be written
	 */
	@Test
	void blankFieldMakesWholeSessionAbsent() throws IOException {
		writeSessionFile("refresh\n\n" + EXPIRY);

		Assertions.assertNull(createStore().load(ACCOUNT_KEY));
	}

	/**
	 * A file with fewer than three lines loads as no session.
	 *
	 * @throws IOException if the test files cannot be written
	 */
	@Test
	void shortFileLoadsAsNoSession() throws IOException {
		writeSessionFile("refresh\naccess");

		Assertions.assertNull(createStore().load(ACCOUNT_KEY));
	}

	/**
	 * Windows line endings are accepted, because each field is stripped of surrounding whitespace.
	 *
	 * @throws IOException if the test files cannot be written
	 */
	@Test
	void crlfFileLoadsEveryField() throws IOException {
		writeSessionFile("refresh\r\naccess\r\n" + EXPIRY + "\r\n");

		Assertions.assertEquals(new AlumiteTokenStore.StoredSession("refresh", "access", EXPIRY, null), createStore().load(ACCOUNT_KEY));
	}

	/**
	 * A fourth line is read as the retry id, and a file from before retry ids loads with none.
	 *
	 * @throws IOException if the test files cannot be written
	 */
	@Test
	void fourthLineIsReadAsRetryId() throws IOException {
		writeSessionFile("refresh\naccess\n" + EXPIRY + "\nretry");

		Assertions.assertEquals(new AlumiteTokenStore.StoredSession("refresh", "access", EXPIRY, "retry"), createStore().load(ACCOUNT_KEY));
	}

	/**
	 * Recording a retry id keeps the stored pair, and saving a completed pair clears the retry id again.
	 *
	 * @throws IOException if the test files cannot be read
	 */
	@Test
	void retryIdRoundTripsAndSaveClearsIt() throws IOException {
		AlumiteTokenStore store = createStore();
		store.save(ACCOUNT_KEY, "refresh", "access", EXPIRY);

		store.saveRetryId(ACCOUNT_KEY, "refresh", "retry");

		Assertions.assertEquals("refresh\naccess\n" + EXPIRY + "\nretry", Files.readString(sessionFile(), StandardCharsets.UTF_8));
		Assertions.assertEquals(new AlumiteTokenStore.StoredSession("refresh", "access", EXPIRY, "retry"), store.load(ACCOUNT_KEY));

		store.save(ACCOUNT_KEY, "next-refresh", "next-access", EXPIRY);

		Assertions.assertEquals(new AlumiteTokenStore.StoredSession("next-refresh", "next-access", EXPIRY, null), store.load(ACCOUNT_KEY));
	}

	/**
	 * A retry id is only recorded against the refresh token the stored session holds; for any other token nothing is written.
	 *
	 * @throws IOException if the test files cannot be read
	 */
	@Test
	void retryIdForAnotherRefreshTokenIsNotRecorded() throws IOException {
		AlumiteTokenStore store = createStore();
		store.save(ACCOUNT_KEY, "refresh", "access", EXPIRY);

		store.saveRetryId(ACCOUNT_KEY, "other-refresh", "retry");

		Assertions.assertEquals(new AlumiteTokenStore.StoredSession("refresh", "access", EXPIRY, null), store.load(ACCOUNT_KEY));
	}

	/**
	 * Account keys are reduced to letters, digits, dots, underscores and dashes; every other character becomes an underscore.
	 */
	@Test
	void accountKeyIsSanitisedToFileName() {
		AlumiteTokenStore store = createStore();

		store.save("fake:player/uuid", "refresh", "access", EXPIRY);

		Assertions.assertTrue(Files.exists(temporaryDirectory.resolve("alumite_sessions").resolve(ACCOUNT_FILE_NAME)));
	}

	/**
	 * A saved session file is readable and writable by its owner only.
	 *
	 * @throws IOException if the file permissions cannot be read
	 */
	@Test
	void savedSessionIsOwnerOnlyOnPosixFileSystems() throws IOException {
		Assumptions.assumeTrue(Files.getFileStore(temporaryDirectory).supportsFileAttributeView("posix"));

		createStore().save(ACCOUNT_KEY, "refresh", "access", EXPIRY);

		Assertions.assertEquals(PosixFilePermissions.fromString("rw-------"), Files.getPosixFilePermissions(sessionFile()));
	}

	/**
	 * Clearing an account deletes its session file, and clearing an account with no file is a no-op.
	 *
	 * @throws IOException if the test files cannot be checked
	 */
	@Test
	void clearDeletesSessionFile() throws IOException {
		AlumiteTokenStore store = createStore();
		store.save(ACCOUNT_KEY, "refresh", "access", EXPIRY);

		store.clear(ACCOUNT_KEY);
		store.clear(ACCOUNT_KEY);

		Assertions.assertFalse(Files.exists(sessionFile()));
		Assertions.assertNull(store.load(ACCOUNT_KEY));
	}
}

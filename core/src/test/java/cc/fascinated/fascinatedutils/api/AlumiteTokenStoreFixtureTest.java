package cc.fascinated.fascinatedutils.api;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Checks that a session file written by the pre-migration mod (the {@code main} branch serialiser: refresh token, access
 * token and access expiry on three lines) loads with every field intact and is rewritten byte-for-byte. Each test works
 * on a copy in a temporary directory.
 */
class AlumiteTokenStoreFixtureTest {
	/** Account key whose sanitised form names the fixture file, exercising the key-to-file mapping. */
	private static final String ACCOUNT_KEY = "fake:player/uuid";

	private static final String FIXTURE_RESOURCE = "fixtures/alumite_sessions/fake_player_uuid";

	@TempDir
	Path temporaryDirectory;

	/**
	 * Copies the fixture session into the store directory under the name the store derives from {@link #ACCOUNT_KEY}.
	 *
	 * @return the copied session file
	 * @throws Exception if the fixture cannot be read or copied
	 */
	private Path copyFixtureIntoStore() throws Exception {
		Path fixtureFile = Path.of(Objects.requireNonNull(getClass().getClassLoader().getResource(FIXTURE_RESOURCE)).toURI());
		Path storeDirectory = temporaryDirectory.resolve("alumite_sessions");
		Files.createDirectories(storeDirectory);
		Path storedFile = storeDirectory.resolve("fake_player_uuid");
		Files.copy(fixtureFile, storedFile);
		return storedFile;
	}

	/**
	 * Reads the checked-in fixture as text so a rewritten session can be compared with it.
	 *
	 * @return the fixture content
	 * @throws Exception if the fixture cannot be read
	 */
	private static String readFixture() throws Exception {
		Path fixtureFile = Path.of(Objects.requireNonNull(AlumiteTokenStoreFixtureTest.class.getClassLoader().getResource(FIXTURE_RESOURCE)).toURI());
		return Files.readString(fixtureFile, StandardCharsets.UTF_8);
	}

	/**
	 * Loading a session written by the pre-migration mod returns the refresh token, access token and expiry unchanged.
	 *
	 * @throws Exception if the test files cannot be written or read
	 */
	@Test
	void preMigrationSessionLoadsEveryField() throws Exception {
		copyFixtureIntoStore();
		AlumiteTokenStore tokenStore = new AlumiteTokenStore(temporaryDirectory);

		AlumiteTokenStore.StoredSession session = tokenStore.load(ACCOUNT_KEY);

		Assertions.assertEquals(new AlumiteTokenStore.StoredSession("fake-refresh-token", "fake-access-token", "2099-01-01T00:00:00Z", null), session);
	}

	/**
	 * Saving a loaded pre-migration session writes the same three lines back, so no field is dropped on rewrite.
	 *
	 * @throws Exception if the test files cannot be written or read
	 */
	@Test
	void preMigrationSessionIsRewrittenUnchanged() throws Exception {
		Path storedFile = copyFixtureIntoStore();
		AlumiteTokenStore tokenStore = new AlumiteTokenStore(temporaryDirectory);
		AlumiteTokenStore.StoredSession session = tokenStore.load(ACCOUNT_KEY);

		tokenStore.save(ACCOUNT_KEY, session.refreshToken(), session.accessToken(), session.accessExpiresAt());

		Assertions.assertEquals(readFixture(), Files.readString(storedFile, StandardCharsets.UTF_8));
	}
}

package cc.fascinated.fascinatedutils.api;

import cc.fascinated.fascinatedutils.api.auth.json.RefreshResponseDTO;
import cc.fascinated.fascinatedutils.platform.client.session.SessionService;
import cc.fascinated.fascinatedutils.platform.environment.BuildInfo;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

/**
 * Pins which startup refresh failures discard the stored refresh token. Only a definitive rejection from the server may
 * discard it; a network or server failure must leave it in place so a later start can retry the refresh.
 */
class AlumiteAuthManagerRefreshTest {
	private static final String ACCOUNT_KEY = "fake:player/uuid";
	private static final String STORED_REFRESH_TOKEN = "stored-refresh-token";
	private static final String STORED_ACCESS_TOKEN = "stored-access-token";
	private static final String EXPIRED_ACCESS_EXPIRY = "2000-01-01T00:00:00Z";
	/**
	 * Shorter than the 16 characters a real Minecraft token has, so the full login is skipped in these tests.
	 */
	private static final String OFFLINE_MINECRAFT_TOKEN = "offline";

	@TempDir
	Path temporaryDirectory;

	/**
	 * Runs startup authentication with an expired stored session whose refresh call fails with the given exception.
	 *
	 * @param refreshFailure the failure the refresh endpoint throws
	 * @return the session still stored on disk, or null if it was discarded
	 */
	private AlumiteTokenStore.StoredSession authenticateWithRefreshFailure(RuntimeException refreshFailure) {
		AlumiteTokenStore tokenStore = new AlumiteTokenStore(temporaryDirectory);
		tokenStore.save(ACCOUNT_KEY, STORED_REFRESH_TOKEN, STORED_ACCESS_TOKEN, EXPIRED_ACCESS_EXPIRY);

		SessionService sessionService = new SessionService() {
			@Override
			public String accountId() {
				return ACCOUNT_KEY;
			}

			@Override
			public String username() {
				return "fake";
			}

			@Override
			public String minecraftAccessToken() {
				return OFFLINE_MINECRAFT_TOKEN;
			}
		};
		Alumite alumite = new Alumite(new BuildInfo("test", "1.0", false), temporaryDirectory, sessionService) {
			@Override
			public RefreshResponseDTO refreshTokens(String refreshToken) {
				throw refreshFailure;
			}
		};
		AlumiteAuthManager authManager = new AlumiteAuthManager(tokenStore, alumite, sessionService);
		authManager.authenticateBlocking(ACCOUNT_KEY, OFFLINE_MINECRAFT_TOKEN);
		return tokenStore.load(ACCOUNT_KEY);
	}

	/**
	 * A connection failure is not a verdict on the refresh token, so it must not discard it.
	 */
	@Test
	void networkFailureKeepsStoredRefreshToken() {
		AlumiteTokenStore.StoredSession stored = authenticateWithRefreshFailure(new AlumiteApiException(null, "Request failed", 0, null));

		Assertions.assertNotNull(stored);
		Assertions.assertEquals(STORED_REFRESH_TOKEN, stored.refreshToken());
	}

	/**
	 * A server error is not a verdict on the refresh token, so it must not discard it.
	 */
	@Test
	void serverErrorKeepsStoredRefreshToken() {
		AlumiteTokenStore.StoredSession stored = authenticateWithRefreshFailure(new AlumiteApiException(null, "HTTP 503", 503, null));

		Assertions.assertNotNull(stored);
		Assertions.assertEquals(STORED_REFRESH_TOKEN, stored.refreshToken());
	}

	/**
	 * A definitive rejection of the refresh token means it can never work again, so it is discarded.
	 */
	@Test
	void rejectedRefreshDiscardsStoredSession() {
		AlumiteTokenStore.StoredSession stored = authenticateWithRefreshFailure(new AlumiteApiException(null, "HTTP 401", 401, null));

		Assertions.assertNull(stored);
	}
}

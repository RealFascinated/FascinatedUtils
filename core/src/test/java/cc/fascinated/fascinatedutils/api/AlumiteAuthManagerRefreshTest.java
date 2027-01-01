package cc.fascinated.fascinatedutils.api;

import cc.fascinated.fascinatedutils.api.auth.json.RefreshResponseDTO;
import cc.fascinated.fascinatedutils.platform.client.session.SessionService;
import cc.fascinated.fascinatedutils.platform.environment.BuildInfo;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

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
	private static final String NEW_ACCESS_TOKEN = "new-access-token";
	private static final String NEW_REFRESH_TOKEN = "new-refresh-token";
	private static final String FUTURE_EXPIRY = "2099-01-01T00:00:00Z";

	@TempDir
	Path temporaryDirectory;

	/**
	 * A session service for an offline account, whose Minecraft token is too short to trigger a full login.
	 *
	 * @return the session service
	 */
	private static SessionService offlineSessionService() {
		return new SessionService() {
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
	}

	/**
	 * Runs startup authentication with an expired stored session whose refresh call fails with the given exception.
	 *
	 * @param refreshFailure the failure the refresh endpoint throws
	 * @return the session still stored on disk, or null if it was discarded
	 */
	private AlumiteTokenStore.StoredSession authenticateWithRefreshFailure(RuntimeException refreshFailure) {
		AlumiteTokenStore tokenStore = new AlumiteTokenStore(temporaryDirectory);
		tokenStore.save(ACCOUNT_KEY, STORED_REFRESH_TOKEN, STORED_ACCESS_TOKEN, EXPIRED_ACCESS_EXPIRY);

		SessionService sessionService = offlineSessionService();
		Alumite alumite = new Alumite(new BuildInfo("test", "1.0", false), temporaryDirectory, sessionService) {
			@Override
			public RefreshResponseDTO refreshTokens(String refreshToken, String retryId) {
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

	/**
	 * A refresh whose response is lost is retried with the same retry id, and the pair from the retry is stored without
	 * a retry id.
	 */
	@Test
	void lostRefreshResponseIsRecoveredByRetryWithSameRetryId() {
		AlumiteTokenStore tokenStore = new AlumiteTokenStore(temporaryDirectory);
		tokenStore.save(ACCOUNT_KEY, STORED_REFRESH_TOKEN, STORED_ACCESS_TOKEN, EXPIRED_ACCESS_EXPIRY);
		SessionService sessionService = offlineSessionService();
		List<String> sentRetryIds = new ArrayList<>();
		Alumite alumite = new Alumite(new BuildInfo("test", "1.0", false), temporaryDirectory, sessionService) {
			@Override
			public RefreshResponseDTO refreshTokens(String refreshToken, String retryId) {
				sentRetryIds.add(retryId);
				if (sentRetryIds.size() == 1) {
					throw new AlumiteApiException(null, "Request failed", 0, null);
				}
				return new RefreshResponseDTO(NEW_ACCESS_TOKEN, FUTURE_EXPIRY, NEW_REFRESH_TOKEN, FUTURE_EXPIRY);
			}
		};

		new AlumiteAuthManager(tokenStore, alumite, sessionService).authenticateBlocking(ACCOUNT_KEY, OFFLINE_MINECRAFT_TOKEN);

		Assertions.assertEquals(2, sentRetryIds.size());
		Assertions.assertNotNull(sentRetryIds.get(0));
		Assertions.assertEquals(sentRetryIds.get(0), sentRetryIds.get(1));
		Assertions.assertEquals(new AlumiteTokenStore.StoredSession(NEW_REFRESH_TOKEN, NEW_ACCESS_TOKEN, FUTURE_EXPIRY, null), tokenStore.load(ACCOUNT_KEY));
	}

	/**
	 * The retry id is on disk before the refresh is sent, and a start after a lost response sends that same id again.
	 */
	@Test
	void retryIdIsStoredBeforeSendingAndReusedAfterRestart() {
		AlumiteTokenStore tokenStore = new AlumiteTokenStore(temporaryDirectory);
		tokenStore.save(ACCOUNT_KEY, STORED_REFRESH_TOKEN, STORED_ACCESS_TOKEN, EXPIRED_ACCESS_EXPIRY);
		SessionService sessionService = offlineSessionService();
		List<String> interruptedRetryIds = new ArrayList<>();
		Alumite interruptedAlumite = new Alumite(new BuildInfo("test", "1.0", false), temporaryDirectory, sessionService) {
			@Override
			public RefreshResponseDTO refreshTokens(String refreshToken, String retryId) {
				Assertions.assertEquals(retryId, tokenStore.load(ACCOUNT_KEY).retryId());
				interruptedRetryIds.add(retryId);
				throw new AlumiteApiException(null, "Request failed", 0, null);
			}
		};
		new AlumiteAuthManager(tokenStore, interruptedAlumite, sessionService).authenticateBlocking(ACCOUNT_KEY, OFFLINE_MINECRAFT_TOKEN);

		List<String> restartedRetryIds = new ArrayList<>();
		Alumite restartedAlumite = new Alumite(new BuildInfo("test", "1.0", false), temporaryDirectory, sessionService) {
			@Override
			public RefreshResponseDTO refreshTokens(String refreshToken, String retryId) {
				restartedRetryIds.add(retryId);
				return new RefreshResponseDTO(NEW_ACCESS_TOKEN, FUTURE_EXPIRY, NEW_REFRESH_TOKEN, FUTURE_EXPIRY);
			}
		};
		new AlumiteAuthManager(new AlumiteTokenStore(temporaryDirectory), restartedAlumite, sessionService).authenticateBlocking(ACCOUNT_KEY, OFFLINE_MINECRAFT_TOKEN);

		Assertions.assertEquals(1, new HashSet<>(interruptedRetryIds).size());
		Assertions.assertEquals(interruptedRetryIds.get(0), restartedRetryIds.get(0));
	}
}

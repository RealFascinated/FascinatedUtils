package cc.fascinated.fascinatedutils.api;

import cc.fascinated.fascinatedutils.Constants;
import cc.fascinated.fascinatedutils.api.auth.json.ChallengeResponseDTO;
import cc.fascinated.fascinatedutils.api.auth.json.RefreshResponseDTO;
import cc.fascinated.fascinatedutils.api.auth.json.VerifyRequestDTO;
import cc.fascinated.fascinatedutils.api.auth.json.VerifyResponseDTO;
import cc.fascinated.fascinatedutils.platform.client.session.SessionService;
import lombok.extern.slf4j.Slf4j;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

@Slf4j
class AlumiteAuthManager {

    private static final int MAX_NETWORK_ATTEMPTS = 3;
    private static final long NETWORK_BACKOFF_MS = 1_000L;
    private static final SecureRandom RETRY_ID_RANDOM = new SecureRandom();

    record SessionState(String accountKey, String accessToken, String refreshToken) {}

    /**
     * How a refresh attempt ended. Only {@link #REJECTED} may discard the stored refresh token.
     */
    enum RefreshOutcome {
        REFRESHED,
        REJECTED,
        TRANSIENT_FAILURE
    }

    private final AtomicReference<SessionState> session = new AtomicReference<>();
    private final Object refreshLock = new Object();
    private final AlumiteTokenStore tokenStore;
    private volatile ScheduledFuture<?> tokenRefreshTask;

    private final Alumite alumite;
    private final SessionService sessionService;

    AlumiteAuthManager(AlumiteTokenStore tokenStore, Alumite alumite, SessionService sessionService) {
        this.tokenStore = tokenStore;
        this.alumite = alumite;
        this.sessionService = sessionService;
    }

    String accessToken() {
        SessionState state = session.get();
        return state != null ? state.accessToken() : null;
    }

    /**
     * Starts authentication on the shared executor so the client thread is never blocked on network calls.
     */
    void authenticate() {
        String accountKey = sessionService.accountId();
        String minecraftAccessToken = sessionService.minecraftAccessToken();
        Constants.EXECUTORS.execute(() -> {
            try {
                authenticateBlocking(accountKey, minecraftAccessToken);
            } catch (Exception exception) {
                log.warn("[Alumite] Authentication failed: {}", exception.getMessage());
            }
        });
    }

    /**
     * Restores the stored session or logs in again, on the calling thread.
     *
     * @param accountKey the account being authenticated
     * @param minecraftAccessToken the Minecraft access token used for a full login
     */
    void authenticateBlocking(String accountKey, String minecraftAccessToken) {
        session.set(new SessionState(accountKey, null, null));

        AlumiteTokenStore.StoredSession stored = tokenStore.load(accountKey);
        if (stored != null) {
            if (isAccessTokenValid(stored.accessExpiresAt())) {
                session.set(new SessionState(accountKey, stored.accessToken(), stored.refreshToken()));
                scheduleTokenRefresh(stored.accessExpiresAt());
                log.info("[Alumite] Resumed session from stored access token.");
                return;
            }
            RefreshOutcome outcome = tryRefresh(accountKey, stored.refreshToken());
            if (outcome == RefreshOutcome.REFRESHED) {
                return;
            }
            if (outcome == RefreshOutcome.TRANSIENT_FAILURE) {
                // The refresh token is still unproven, so keep it in memory for a later retry and on disk for the next start.
                session.set(new SessionState(accountKey, null, stored.refreshToken()));
                performFullLogin(accountKey, minecraftAccessToken);
                return;
            }
        }
        tokenStore.clear(accountKey);
        performFullLogin(accountKey, minecraftAccessToken);
    }

    boolean tryRefreshActive() {
        SessionState state = session.get();
        return state != null && state.refreshToken() != null && tryRefresh(state.accountKey(), state.refreshToken()) == RefreshOutcome.REFRESHED;
    }

    /**
     * Refreshes the session using the given refresh token. Refreshes are serialized; if the active session has
     * already rotated past the given token the refresh is treated as done, and the session is only cleared when the
     * failing token is still the active one. Only a definitive rejection by the server clears the session; a network
     * or server failure leaves the session untouched so the refresh token can be retried.
     *
     * @param accountKey the account the session belongs to
     * @param refreshToken the refresh token to redeem
     * @return how the refresh ended
     */
    private RefreshOutcome tryRefresh(String accountKey, String refreshToken) {
        synchronized (refreshLock) {
            SessionState active = session.get();
            if (active != null && active.refreshToken() != null && !active.refreshToken().equals(refreshToken)) {
                return active.accessToken() != null ? RefreshOutcome.REFRESHED : RefreshOutcome.TRANSIENT_FAILURE;
            }
            try {
                String retryId = retryIdFor(accountKey, refreshToken);
                RefreshResponseDTO refreshResponse = withNetworkRetry(() -> alumite.refreshTokens(refreshToken, retryId));
                storeSession(accountKey, refreshResponse.accessToken(), refreshResponse.refreshToken(), refreshResponse.accessExpiresAt());
                log.info("[Alumite] Session refreshed.");
                return RefreshOutcome.REFRESHED;
            } catch (Exception exception) {
                if (!isDefinitiveRejection(exception)) {
                    log.warn("[Alumite] Refresh failed, keeping the stored session: {}", exception.getMessage());
                    return RefreshOutcome.TRANSIENT_FAILURE;
                }
                session.updateAndGet(state -> {
                    if (state == null) {
                        return null;
                    }
                    boolean failingTokenIsActive = state.refreshToken() == null || state.refreshToken().equals(refreshToken);
                    return failingTokenIsActive ? new SessionState(state.accountKey(), null, null) : state;
                });
                log.warn("[Alumite] Refresh rejected: {}", exception.getMessage());
                return RefreshOutcome.REJECTED;
            }
        }
    }

    /**
     * Returns the retry id for redeeming a refresh token. The id already stored for that token is reused, so a retry
     * after a lost response or after a restart reaches the server with the id it already saw. A new id is written to
     * disk before the refresh is sent.
     *
     * @param accountKey the account the session belongs to
     * @param refreshToken the refresh token about to be redeemed
     * @return the retry id to send with the refresh
     */
    private String retryIdFor(String accountKey, String refreshToken) {
        AlumiteTokenStore.StoredSession stored = tokenStore.load(accountKey);
        if (stored != null && refreshToken.equals(stored.refreshToken()) && stored.retryId() != null) {
            return stored.retryId();
        }
        String retryId = newRetryId();
        tokenStore.saveRetryId(accountKey, refreshToken, retryId);
        return retryId;
    }

    /**
     * Creates a random 256-bit retry id.
     *
     * @return the retry id, base64url encoded without padding
     */
    private static String newRetryId() {
        byte[] bytes = new byte[32];
        RETRY_ID_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /**
     * Tells whether a refresh failure means the server rejected the refresh token itself. Network failures, timeouts,
     * rate limits and server errors say nothing about the token.
     *
     * @param exception the failure thrown by the refresh call
     * @return true if the stored refresh token can never succeed again
     */
    private static boolean isDefinitiveRejection(Exception exception) {
        if (!(exception instanceof AlumiteApiException apiException)) {
            return false;
        }
        int statusCode = apiException.getStatusCode();
        boolean clientError = statusCode >= 400 && statusCode < 500;
        return clientError && statusCode != 408 && statusCode != 429;
    }

    /**
     * Keeps a newly issued session in memory, persists its refresh token and schedules the next refresh.
     *
     * @param accountKey the account the session belongs to
     * @param accessToken the new access token
     * @param refreshToken the new refresh token
     * @param accessExpiresAt when the access token expires, as the API reported it
     */
    private void storeSession(String accountKey, String accessToken, String refreshToken, String accessExpiresAt) {
        session.set(new SessionState(accountKey, accessToken, refreshToken));
        tokenStore.save(accountKey, refreshToken, accessToken, accessExpiresAt);
        scheduleTokenRefresh(accessExpiresAt);
    }

    private void performFullLogin(String accountKey, String minecraftAccessToken) {
        if (minecraftAccessToken.length() < 16) {
            log.info("[Alumite] Skipping auth — offline/dev session detected.");
            return;
        }
        try {
            ChallengeResponseDTO challenge = withNetworkRetry(alumite::requestChallenge);
            VerifyResponseDTO result = withNetworkRetry(() -> alumite.verifyMinecraft(new VerifyRequestDTO(challenge.challengeId(), challenge.nonce(), minecraftAccessToken)));
            storeSession(accountKey, result.accessToken(), result.refreshToken(), result.accessExpiresAt());
            log.info("[Alumite] Authenticated as {}", alumite.getSelfUser().minecraftName());
        } catch (Exception exception) {
            log.warn("[Alumite] Login failed: {}", exception.getMessage());
        }
    }

    /**
     * Retries a call a bounded number of times with backoff when it fails with a network error. HTTP 429 and 5xx are
     * already retried inside the HTTP client.
     *
     * @param call the request to run
     * @param <T> the result type
     * @return the result of the first successful attempt
     */
    private <T> T withNetworkRetry(Supplier<T> call) {
        for (int attempt = 1; ; attempt++) {
            try {
                return call.get();
            } catch (AlumiteApiException exception) {
                if (exception.getStatusCode() != 0 || attempt >= MAX_NETWORK_ATTEMPTS || Thread.currentThread().isInterrupted()) {
                    throw exception;
                }
                try {
                    Thread.sleep(NETWORK_BACKOFF_MS << (attempt - 1));
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    throw exception;
                }
            }
        }
    }

    private void scheduleTokenRefresh(String accessExpiresAt) {
        if (tokenRefreshTask != null) {
            tokenRefreshTask.cancel(false);
        }
        if (accessExpiresAt == null) {
            return;
        }
        try {
            long delayMs = Math.max(0L, Instant.parse(accessExpiresAt).toEpochMilli() - System.currentTimeMillis() - 60_000L);
            tokenRefreshTask = Constants.SCHEDULED_POOL.schedule(() -> {
                SessionState current = session.get();
                if (current != null && current.refreshToken() != null) {
                    log.info("[Alumite] Refreshing access token...");
                    tryRefresh(current.accountKey(), current.refreshToken());
                }
            }, delayMs, TimeUnit.MILLISECONDS);
        } catch (Exception exception) {
            log.warn("[Alumite] Failed to schedule token refresh: {}", exception.getMessage());
        }
    }

    private boolean isAccessTokenValid(String accessExpiresAt) {
        if (accessExpiresAt == null) {
            return false;
        }
        try {
            return Instant.parse(accessExpiresAt).toEpochMilli() - System.currentTimeMillis() > 60_000L;
        } catch (Exception exception) {
            return false;
        }
    }
}

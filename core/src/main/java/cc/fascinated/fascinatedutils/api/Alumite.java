package cc.fascinated.fascinatedutils.api;

import cc.fascinated.fascinatedutils.Constants;
import cc.fascinated.fascinatedutils.api.auth.json.*;
import cc.fascinated.fascinatedutils.api.internal.AlumiteHttpClient;
import cc.fascinated.fascinatedutils.api.user.json.UserDTO;
import cc.fascinated.fascinatedutils.event.impl.lifecycle.ClientStartedEvent;
import cc.fascinated.fascinatedutils.platform.environment.BuildInfo;
import cc.fascinated.fascinatedutils.common.AlumiteEnvironment;
import lombok.Getter;
import lombok.experimental.Accessors;
import meteordevelopment.orbit.EventHandler;

import cc.fascinated.fascinatedutils.platform.client.session.SessionService;
import java.net.http.HttpClient;
import java.time.Duration;
import java.nio.file.Path;

@Accessors(fluent = true)
public class Alumite {

    private final HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    @Getter
    private final AlumiteHttpClient http;
    private final AlumiteAuthManager authManager;

    public Alumite(BuildInfo buildInfo, Path dataDirectory, SessionService sessionService) {
        this.authManager = new AlumiteAuthManager(new AlumiteTokenStore(dataDirectory), this, sessionService);
        this.http = new AlumiteHttpClient(httpClient, AlumiteEnvironment.userAgent(buildInfo), Constants.GSON, authManager::accessToken, authManager::tryRefreshActive);
    }

    /**
     * Redeems a refresh token. A retry id lets the server recognise a replay of a refresh whose response was lost.
     *
     * @param refreshToken the refresh token to redeem
     * @param retryId the id this refresh and its retries are sent with
     * @return the new token pair
     */
    public RefreshResponseDTO refreshTokens(String refreshToken, String retryId) {
        return http.post("/auth/refresh").unauthenticated().body(new RefreshRequestDTO(refreshToken, retryId)).execute(RefreshResponseDTO.class);
    }

    public ChallengeResponseDTO requestChallenge() {
        return http.post("/auth/challenge").unauthenticated().rawBody("{}").execute(ChallengeResponseDTO.class);
    }

    public VerifyResponseDTO verifyMinecraft(VerifyRequestDTO request) {
        return http.post("/auth/minecraft/verify").unauthenticated().body(request).execute(VerifyResponseDTO.class);
    }

    public UserDTO getSelfUser() {
        return http.get("/users/@me").execute(UserDTO.class);
    }

    @EventHandler
    private void alumite$onClientStarted(ClientStartedEvent event) {
        authManager.authenticate();
    }
}

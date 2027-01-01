package cc.fascinated.fascinatedutils.api;

import cc.fascinated.fascinatedutils.systems.config.io.AtomicFiles;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Slf4j
class AlumiteTokenStore {

    /**
     * A stored session. {@code retryId} is set while a refresh of {@code refreshToken} is in flight, so that a later
     * attempt can replay it with the same id; it is null for sessions saved by older versions and once a new pair lands.
     */
    record StoredSession(String refreshToken, String accessToken, String accessExpiresAt, String retryId) {}


    private final Path storeDirectory;

    AlumiteTokenStore(Path dataDirectory) {
        storeDirectory = dataDirectory.resolve("alumite_sessions");
    }

    private Path storePath(String accountKey) {
        return storeDirectory.resolve(sanitizeAccountKey(accountKey));
    }

    StoredSession load(String accountKey) {
        Path path = storePath(accountKey);
        if (!Files.exists(path)) {
            return null;
        }
        try {
            String[] lines = Files.readString(path).strip().split("\n", 4);
            if (lines.length < 3) {
                return null;
            }
            String refreshToken = lines[0].strip();
            String accessToken = lines[1].strip();
            String accessExpiresAt = lines[2].strip();
            if (refreshToken.isEmpty() || accessToken.isEmpty() || accessExpiresAt.isEmpty()) {
                return null;
            }
            String retryId = lines.length == 4 && !lines[3].isBlank() ? lines[3].strip() : null;
            return new StoredSession(refreshToken, accessToken, accessExpiresAt, retryId);
        } catch (IOException ioException) {
            log.warn("[Alumite] Failed to read session store: {}", ioException.getMessage());
            return null;
        }
    }

    /**
     * Saves a session pair and clears any retry id, because the pair is the result of a completed refresh.
     *
     * @param accountKey the account the session belongs to
     * @param refreshToken the refresh token of the pair
     * @param accessToken the access token of the pair
     * @param accessExpiresAt when the access token expires
     */
    void save(String accountKey, String refreshToken, String accessToken, String accessExpiresAt) {
        write(accountKey, refreshToken, accessToken, accessExpiresAt, null);
    }

    /**
     * Records the retry id of a refresh about to be sent, keeping the stored session intact. Does nothing when no session
     * is stored for the refresh token, since there is then no session to resume from.
     *
     * @param accountKey the account the session belongs to
     * @param refreshToken the refresh token being redeemed
     * @param retryId the retry id the refresh is sent with
     */
    void saveRetryId(String accountKey, String refreshToken, String retryId) {
        StoredSession stored = load(accountKey);
        if (stored == null || !stored.refreshToken().equals(refreshToken)) {
            return;
        }
        write(accountKey, stored.refreshToken(), stored.accessToken(), stored.accessExpiresAt(), retryId);
    }

    private void write(String accountKey, String refreshToken, String accessToken, String accessExpiresAt, String retryId) {
        try {
            Path path = storePath(accountKey);
            Files.createDirectories(path.getParent());
            String content = refreshToken + "\n" + (accessToken != null ? accessToken : "") + "\n" + (accessExpiresAt != null ? accessExpiresAt : "");
            if (retryId != null) {
                content += "\n" + retryId;
            }
            AtomicFiles.INSTANCE.writeAtomically(path, content);
        } catch (IOException ioException) {
            log.warn("[Alumite] Failed to save session: {}", ioException.getMessage());
        }
    }

    void clear(String accountKey) {
        try {
            Files.deleteIfExists(storePath(accountKey));
        } catch (IOException ioException) {
            log.warn("[Alumite] Failed to clear session: {}", ioException.getMessage());
        }
    }

    private String sanitizeAccountKey(String accountKey) {
        return accountKey.replaceAll("[^A-Za-z0-9._-]", "_");
    }
}

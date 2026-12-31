package cc.fascinated.fascinatedutils.platform.client;

/**
 * Provides the current account credentials for the authentication handshake.
 */
public interface SessionService {
    /**
     * Reads the signed-in account identifier.
     *
     * @return the current account identifier
     */
    String accountId();

    /**
     * Reads the access token for immediate use in the handshake.
     *
     * @return the current access token
     */
    String minecraftAccessToken();
}

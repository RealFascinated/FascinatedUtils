package cc.fascinated.fascinatedutils.platform.client.session;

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
     * Reads the signed-in account's name, as other players and chat mentions show it.
     *
     * @return the current account name
     */
    String username();

    /**
     * Reads the access token for immediate use in the handshake.
     *
     * @return the current access token
     */
    String minecraftAccessToken();
}

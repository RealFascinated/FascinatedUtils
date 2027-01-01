package cc.fascinated.fascinatedutils.platform.environment.resource;

/**
 * Reloads the client resource packs, for example after a shader pack change leaves cached pipelines stale.
 */
public interface ResourceReload {
    /**
     * Starts a full resource pack reload on the client.
     */
    void reload();
}

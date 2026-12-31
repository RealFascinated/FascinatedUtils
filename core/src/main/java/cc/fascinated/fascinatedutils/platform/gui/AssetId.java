package cc.fascinated.fascinatedutils.platform.gui;

/**
 * A namespaced asset name that can be resolved by the platform.
 *
 * @param namespace the asset namespace
 * @param path the path within the namespace
 */
public record AssetId(String namespace, String path) {
}

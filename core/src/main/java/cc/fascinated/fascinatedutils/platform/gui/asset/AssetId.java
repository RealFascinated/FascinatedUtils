package cc.fascinated.fascinatedutils.platform.gui.asset;

/**
 * A namespaced asset name that can be resolved by the platform.
 *
 * @param namespace the asset namespace
 * @param path the path within the namespace
 */
public record AssetId(String namespace, String path) {
    /** The namespace used when a name has none, matching Minecraft's identifier rules. */
    private static final String DEFAULT_NAMESPACE = "minecraft";

    /**
     * Parses an asset name with the same rules as Minecraft's identifier parsing, so names from game data resolve
     * identically on every target.
     *
     * @param source the name, with an optional namespace separated by a colon
     * @return the parsed asset name, or null when the name is invalid
     */
    public static AssetId parse(String source) {
        int separatorIndex = source.indexOf(':');
        if (separatorIndex < 0) {
            return isValidPath(source) ? new AssetId(DEFAULT_NAMESPACE, source) : null;
        }
        String path = source.substring(separatorIndex + 1);
        if (!isValidPath(path)) {
            return null;
        }
        if (separatorIndex == 0) {
            return new AssetId(DEFAULT_NAMESPACE, path);
        }
        String namespace = source.substring(0, separatorIndex);
        return isValidNamespace(namespace) ? new AssetId(namespace, path) : null;
    }

    private static boolean isValidNamespace(String namespace) {
        return !namespace.equals("..") && namespace.chars().allMatch(AssetId::isValidNamespaceCharacter);
    }

    private static boolean isValidPath(String path) {
        return path.chars().allMatch(character -> isValidNamespaceCharacter(character) || character == '/');
    }

    private static boolean isValidNamespaceCharacter(int character) {
        return character == '_' || character == '-' || (character >= 'a' && character <= 'z')
                || (character >= '0' && character <= '9') || character == '.';
    }
}

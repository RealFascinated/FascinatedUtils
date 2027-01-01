package cc.fascinated.fascinatedutils.platform.environment;

/**
 * Identifies the running mod build and its game version.
 *
 * @param modVersion the running mod version
 * @param minecraftVersion the running Minecraft version
 * @param development whether the client is running in a development environment
 */
public record BuildInfo(String modVersion, String minecraftVersion, boolean development) {
    /**
     * The mod identifier used for assets and loader metadata.
     */
    public static final String MOD_ID = "alumite";
}

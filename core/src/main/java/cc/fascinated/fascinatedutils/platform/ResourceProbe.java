package cc.fascinated.fascinatedutils.platform;

/**
 * Checks the resources available in the active resource packs.
 */
public interface ResourceProbe {
    /**
     * Checks for a resource.
     *
     * @param assetId the resource asset name
     * @return whether the resource exists
     */
    boolean exists(AssetId assetId);
}

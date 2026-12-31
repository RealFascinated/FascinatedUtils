package cc.fascinated.fascinatedutils.platform.environment;

import cc.fascinated.fascinatedutils.platform.gui.AssetId;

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

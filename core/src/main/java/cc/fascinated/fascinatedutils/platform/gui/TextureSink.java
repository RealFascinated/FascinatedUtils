package cc.fascinated.fascinatedutils.platform.gui;

/**
 * Registers and releases textures on the client thread.
 */
public interface TextureSink {
    /**
     * Takes ownership of a decoded image and registers it before returning.
     *
     * @param assetId the texture asset name
     * @param image the ready image to transfer to the sink
     */
    void upload(AssetId assetId, DecodedImage image);

    /**
     * Releases a registered texture.
     *
     * @param assetId the texture asset name
     */
    void release(AssetId assetId);
}

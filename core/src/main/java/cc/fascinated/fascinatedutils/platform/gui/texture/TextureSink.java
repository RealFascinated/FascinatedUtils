package cc.fascinated.fascinatedutils.platform.gui.texture;

import cc.fascinated.fascinatedutils.platform.gui.asset.AssetId;
import java.io.IOException;

/**
 * Decodes images and registers and releases textures. Decoding may run on any thread; registering and releasing
 * must run on the client thread.
 */
public interface TextureSink {
    /**
     * Decodes encoded image bytes and scales them down to a maximum height, keeping the aspect ratio.
     *
     * @param bytes the encoded image file contents
     * @param maxHeight the largest height to keep in pixels, or zero or less to keep the original size
     * @return the decoded image, owned by the caller until it is uploaded or closed
     * @throws IOException if the bytes are not a readable image
     */
    DecodedImage decode(byte[] bytes, int maxHeight) throws IOException;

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

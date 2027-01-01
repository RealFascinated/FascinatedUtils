package cc.fascinated.fascinatedutils.systems.texture;

import cc.fascinated.fascinatedutils.platform.gui.asset.AssetId;
import cc.fascinated.fascinatedutils.platform.gui.texture.DecodedImage;
import cc.fascinated.fascinatedutils.platform.gui.asset.MinecraftAsset;
import cc.fascinated.fascinatedutils.platform.gui.asset.MinecraftGuiAssets;
import cc.fascinated.fascinatedutils.platform.gui.texture.TextureSink;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.resources.Identifier;

import java.io.IOException;

/**
 * Decodes images with the vanilla image reader and registers them as textures on the Minecraft texture manager. Each
 * version's {@code MinecraftTextureSink} extends this class and implements the register and release hooks with its own
 * texture API. Uploading and releasing must be called on the client thread; decoding may run on any thread.
 */
public abstract class AbstractMinecraftTextureSink implements TextureSink {
    private final MinecraftGuiAssets assets;

    /**
     * Creates a sink that drops the resolved handles of an asset whenever its texture is registered or released.
     *
     * @param assets the GUI asset handles that cache the resolved textures
     */
    protected AbstractMinecraftTextureSink(MinecraftGuiAssets assets) {
        this.assets = assets;
    }

    /**
     * Decodes the bytes with the vanilla image reader and scales them down to the largest height asked for.
     *
     * @param bytes the encoded image file contents
     * @param maxHeight the largest height to keep in pixels, or zero or less to keep the original size
     * @return the decoded image, owned by the caller
     * @throws IOException if the bytes are not a readable image
     */
    @Override
    public DecodedImage decode(byte[] bytes, int maxHeight) throws IOException {
        return new NativeDecodedImage(downscale(NativeImage.read(bytes), maxHeight));
    }

    /**
     * Scales an image down to the maximum height, keeping its aspect ratio. The original is closed when it is replaced.
     *
     * @param image the decoded image
     * @param maxHeight the largest height to keep in pixels, or zero or less to keep the original size
     * @return the scaled image, or the same image when it is already within the limit
     */
    private static NativeImage downscale(NativeImage image, int maxHeight) {
        if (maxHeight <= 0 || image.getHeight() <= maxHeight) {
            return image;
        }
        int scaledWidth = Math.max(1, (int) Math.round((double) image.getWidth() * maxHeight / image.getHeight()));
        NativeImage scaled = new NativeImage(image.format(), scaledWidth, maxHeight, false);
        try {
            image.resizeSubRectTo(0, 0, image.getWidth(), image.getHeight(), scaled);
        } catch (RuntimeException exception) {
            scaled.close();
            image.close();
            throw exception;
        }
        image.close();
        return scaled;
    }

    /**
     * Uploads the image as a texture and closes the native image afterwards.
     *
     * @param assetId      the texture asset name
     * @param decodedImage a {@link NativeDecodedImage} produced by the texture decoder
     */
    @Override
    public void upload(AssetId assetId, DecodedImage decodedImage) {
        NativeImage image = ((NativeDecodedImage) decodedImage).image();
        Identifier identifier = MinecraftAsset.identifier(assetId);
        registerTexture(identifier, image);
        assets.clearResolved(assetId);
    }

    /**
     * Releases the texture registered under the asset name.
     *
     * @param assetId the texture asset name
     */
    @Override
    public void release(AssetId assetId) {
        releaseTexture(MinecraftAsset.identifier(assetId));
        assets.clearResolved(assetId);
    }

    /**
     * Registers the image as a texture under the identifier. The implementation takes ownership of the image and closes it.
     *
     * @param identifier the identifier the texture is registered under
     * @param image the decoded pixels to upload
     */
    protected abstract void registerTexture(Identifier identifier, NativeImage image);

    /**
     * Removes the texture registered under the identifier.
     *
     * @param identifier the identifier the texture is registered under
     */
    protected abstract void releaseTexture(Identifier identifier);
}

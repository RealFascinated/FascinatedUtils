package cc.fascinated.fascinatedutils.systems.texture;

import cc.fascinated.fascinatedutils.platform.gui.asset.AssetId;
import cc.fascinated.fascinatedutils.platform.gui.texture.DecodedImage;
import cc.fascinated.fascinatedutils.platform.gui.asset.MinecraftAsset;
import cc.fascinated.fascinatedutils.platform.gui.asset.MinecraftGuiAssets;
import cc.fascinated.fascinatedutils.platform.gui.texture.TextureSink;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

import java.io.IOException;

/**
 * Decodes images with the vanilla image reader and registers them as dynamic textures on the Minecraft texture
 * manager. Uploading and releasing must be called on the client thread; decoding may run on any thread.
 */
public class MinecraftTextureSink implements TextureSink {
    private final MinecraftGuiAssets assets;

    /**
     * Creates a sink that drops the resolved handles of an asset whenever its texture is registered or released.
     *
     * @param assets the GUI asset handles that cache the resolved textures
     */
    public MinecraftTextureSink(MinecraftGuiAssets assets) {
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
     * Uploads the image as a dynamic texture and closes the native image afterwards.
     *
     * @param assetId      the texture asset name
     * @param decodedImage a {@link NativeDecodedImage} produced by the texture decoder
     */
    @Override
    public void upload(AssetId assetId, DecodedImage decodedImage) {
        NativeImage image = ((NativeDecodedImage) decodedImage).image();
        Identifier identifier = MinecraftAsset.identifier(assetId);
        DynamicTexture texture;
        try {
            texture = new DynamicTexture(identifier::toString, image);
            texture.upload();
        } finally {
            image.close();
        }
        Minecraft.getInstance().getTextureManager().register(identifier, texture);
        assets.clearResolved(assetId);
    }

    /**
     * Releases the texture registered under the asset name.
     *
     * @param assetId the texture asset name
     */
    @Override
    public void release(AssetId assetId) {
        Minecraft.getInstance().getTextureManager().release(MinecraftAsset.identifier(assetId));
        assets.clearResolved(assetId);
    }
}

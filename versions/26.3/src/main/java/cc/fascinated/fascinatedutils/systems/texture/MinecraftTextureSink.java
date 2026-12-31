package cc.fascinated.fascinatedutils.systems.texture;

import cc.fascinated.fascinatedutils.platform.gui.AssetId;
import cc.fascinated.fascinatedutils.platform.gui.DecodedImage;
import cc.fascinated.fascinatedutils.platform.gui.MinecraftAsset;
import cc.fascinated.fascinatedutils.platform.gui.TextureSink;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/**
 * Registers decoded images as dynamic textures on the Minecraft texture manager. Must be called on the client thread.
 */
public class MinecraftTextureSink implements TextureSink {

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
    }

    /**
     * Releases the texture registered under the asset name.
     *
     * @param assetId the texture asset name
     */
    @Override
    public void release(AssetId assetId) {
        Minecraft.getInstance().getTextureManager().release(MinecraftAsset.identifier(assetId));
    }
}

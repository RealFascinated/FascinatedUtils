package cc.fascinated.fascinatedutils.systems.texture;

import cc.fascinated.fascinatedutils.platform.gui.asset.MinecraftGuiAssets;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/**
 * Registers decoded images as dynamic textures on the Minecraft 1.21.11 texture manager.
 */
public class MinecraftTextureSink extends AbstractMinecraftTextureSink {
    /**
     * Creates a sink that drops the resolved handles of an asset whenever its texture is registered or released.
     *
     * @param assets the GUI asset handles that cache the resolved textures
     */
    public MinecraftTextureSink(MinecraftGuiAssets assets) {
        super(assets);
    }

    @Override
    protected void registerTexture(Identifier identifier, NativeImage image) {
        DynamicTexture texture;
        try {
            texture = new DynamicTexture(identifier::toString, image);
            texture.upload();
        } finally {
            image.close();
        }
        Minecraft.getInstance().getTextureManager().register(identifier, texture);
    }

    @Override
    protected void releaseTexture(Identifier identifier) {
        Minecraft.getInstance().getTextureManager().release(identifier);
    }
}

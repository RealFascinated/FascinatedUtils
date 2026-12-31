package cc.fascinated.fascinatedutils.systems.texture;

import cc.fascinated.fascinatedutils.platform.gui.asset.MinecraftGuiAssets;
import cc.fascinated.fascinatedutils.platform.gui.texture.DynamicTextureRegistry;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.resources.Identifier;

/**
 * Registers decoded images as textures on the Minecraft 26.4.1 texture manager through the registry that owns their GPU resources.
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
        try {
            DynamicTextureRegistry.INSTANCE.register(identifier, identifier::toString, image);
        } finally {
            image.close();
        }
    }

    @Override
    protected void releaseTexture(Identifier identifier) {
        DynamicTextureRegistry.INSTANCE.release(identifier);
    }
}

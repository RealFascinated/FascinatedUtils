package cc.fascinated.fascinatedutils.renderer.texture;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.texture.AbstractTexture;

/**
 * Builds the GUI texture setup for a Minecraft texture. Lives apart from {@code MeshRenderer} because the texture type
 * differs per game version, and each version provides its own copy of this class.
 */
public class LinearTextureSetup {

    /**
     * Texture setup that samples the given texture with linear filtering and edge clamping.
     *
     * @param texture the texture to sample
     * @return a setup equal to any other setup built for the same texture
     */
    public static TextureSetup of(AbstractTexture texture) {
        return TextureSetup.singleTexture(texture.getTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
    }
}

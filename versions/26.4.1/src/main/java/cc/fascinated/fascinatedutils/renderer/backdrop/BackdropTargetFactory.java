package cc.fascinated.fascinatedutils.renderer.backdrop;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.textures.FilterMode;
import net.minecraft.client.gui.render.TextureSetup;

/**
 * Creates the backdrop's colour target and the texture setup that samples it on 26.4.1, where {@link TextureTarget} takes colour and depth formats.
 */
public class BackdropTargetFactory {
    /**
     * Creates a colour-only target the backdrop chain writes to and panels sample from.
     *
     * @param width  the target width in texels
     * @param height the target height in texels
     * @return a new target with no depth buffer
     */
    public static RenderTarget create(int width, int height) {
        return new TextureTarget("alumite backdrop", width, height, GpuFormat.RGBA8_UNORM, null);
    }

    /**
     * Texture setup that samples the backdrop with linear filtering and edge clamping.
     *
     * @param target the backdrop target created by {@link #create}
     * @return a texture setup for the target's colour texture
     */
    public static TextureSetup textureSetup(RenderTarget target) {
        return TextureSetup.singleTexture(target.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
    }
}

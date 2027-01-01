package cc.fascinated.fascinatedutils.renderer.text.render;

import net.minecraft.client.gui.render.TextureSetup;
import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;

/**
 * Objects that GUI glyphs share instead of creating their own for every glyph in every frame. GUI glyphs are meshed one
 * at a time on the render thread, and a glyph only reads its matrix while it writes its vertices.
 */
public class SharedGlyphState {
    private final Matrix4f poseMatrix = new Matrix4f();
    @Nullable
    private TextureSetup lastTextureSetup;

    /**
     * Returns the shared matrix, reset to identity like a new one.
     *
     * @return the matrix to hold the current glyph's pose
     */
    public Matrix4f identityMatrix() {
        return poseMatrix.identity();
    }

    /**
     * Returns the previous glyph's texture setup when it has the same textures, as neighbouring glyphs usually do.
     *
     * @param texture the glyph's sheet
     * @param sampler the sampler of the sheet
     * @param lightmap the current lightmap texture
     * @return the previous texture setup, or null when a new one is needed
     */
    @Nullable
    public TextureSetup findTextureSetup(Object texture, Object sampler, Object lightmap) {
        TextureSetup candidate = lastTextureSetup;
        if (candidate != null && candidate.texure0() == texture && candidate.sampler0() == sampler && candidate.texure2() == lightmap) {
            return candidate;
        }
        return null;
    }

    /**
     * Keeps a texture setup for the glyphs that follow.
     *
     * @param textureSetup the texture setup vanilla created
     * @return the same texture setup
     */
    public TextureSetup remember(TextureSetup textureSetup) {
        lastTextureSetup = textureSetup;
        return textureSetup;
    }
}

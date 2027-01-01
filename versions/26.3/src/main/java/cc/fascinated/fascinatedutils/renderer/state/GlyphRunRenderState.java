package cc.fascinated.fascinatedutils.renderer.state;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import cc.fascinated.fascinatedutils.renderer.geometry.GlyphRunGeometry;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import org.joml.Matrix3x2fc;
import org.jspecify.annotations.Nullable;

/**
 * A run of text glyph quads sharing one atlas texture and color, submitted as a single element so layering cost does
 * not grow with the glyph count. Quads are stored as {@code x0, y0, x1, y1, u0, v0, u1, v1} floats.
 */
public class GlyphRunRenderState extends GlyphRunGeometry implements GuiElementRenderState {
    private final TextureSetup textureSetup;
    @Nullable
    private final ScreenRectangle scissorArea;
    @Nullable
    private final ScreenRectangle bounds;

    /**
     * Creates a glyph run.
     *
     * @param textureSetup linearly filtered atlas texture setup
     * @param pose         immutable pose copy; shared between elements, never mutated
     * @param glyphs       packed glyph quads; ownership passes to the state
     * @param glyphCount   number of glyphs in {@code glyphs}
     * @param color        packed ARGB color of every glyph
     * @param scissorArea  active scissor in screen space, or null
     */
    public GlyphRunRenderState(TextureSetup textureSetup, Matrix3x2fc pose, float[] glyphs, int glyphCount, int color, @Nullable ScreenRectangle scissorArea) {
        super(pose, glyphs, glyphCount, color);
        this.textureSetup = textureSetup;
        this.scissorArea = scissorArea;
        this.bounds = computeBounds(scissorArea);
    }

    @Nullable
    @Override
    public ScreenRectangle bounds() {
        return bounds;
    }

    @Override
    public RenderPipeline pipeline() {
        return RenderPipelines.GUI_TEXTURED;
    }

    @Override
    public TextureSetup textureSetup() {
        return textureSetup;
    }

    @Nullable
    @Override
    public ScreenRectangle scissorArea() {
        return scissorArea;
    }
}

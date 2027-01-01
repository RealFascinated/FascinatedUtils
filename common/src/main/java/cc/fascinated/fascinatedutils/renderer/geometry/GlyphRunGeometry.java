package cc.fascinated.fascinatedutils.renderer.geometry;

import cc.fascinated.fascinatedutils.renderer.state.GuiBounds;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import org.joml.Matrix3x2fc;
import org.jspecify.annotations.Nullable;

/**
 * Writes a run of glyphs stored as position and UV edges, eight floats per glyph.
 */
public abstract class GlyphRunGeometry {
    public static final int FLOATS_PER_GLYPH = 8;
    private final Matrix3x2fc pose;
    private final float[] glyphs;
    private final int glyphCount;
    private final int color;

    protected GlyphRunGeometry(Matrix3x2fc pose, float[] glyphs, int glyphCount, int color) {
        this.pose = pose;
        this.glyphs = glyphs;
        this.glyphCount = glyphCount;
        this.color = color;
    }

    /**
     * Computes the screen-space bounds of every glyph in this run.
     *
     * @param scissorArea the active scissor in screen space, or null
     * @return the bounds of the run, or null when it holds no glyphs
     */
    protected final @Nullable ScreenRectangle computeBounds(@Nullable ScreenRectangle scissorArea) {
        if (glyphCount == 0) {
            return null;
        }
        float minX = Float.MAX_VALUE;
        float minY = Float.MAX_VALUE;
        float maxX = -Float.MAX_VALUE;
        float maxY = -Float.MAX_VALUE;
        for (int glyph = 0; glyph < glyphCount; glyph++) {
            int base = glyph * FLOATS_PER_GLYPH;
            minX = Math.min(minX, glyphs[base]);
            minY = Math.min(minY, glyphs[base + 1]);
            maxX = Math.max(maxX, glyphs[base + 2]);
            maxY = Math.max(maxY, glyphs[base + 3]);
        }
        return GuiBounds.of(pose, minX, minY, maxX, maxY, scissorArea);
    }

    /**
     * Emits this shape's vertices in draw order.
     *
     * @param buffer the target vertex buffer
     */
    public void buildVertices(VertexConsumer buffer) {
        for (int glyph = 0; glyph < glyphCount; glyph++) {
            int base = glyph * FLOATS_PER_GLYPH;
            float left = glyphs[base];
            float top = glyphs[base + 1];
            float right = glyphs[base + 2];
            float bottom = glyphs[base + 3];
            float uvLeft = glyphs[base + 4];
            float uvTop = glyphs[base + 5];
            float uvRight = glyphs[base + 6];
            float uvBottom = glyphs[base + 7];
            buffer.addVertexWith2DPose(pose, left, top).setUv(uvLeft, uvTop).setColor(color);
            buffer.addVertexWith2DPose(pose, left, bottom).setUv(uvLeft, uvBottom).setColor(color);
            buffer.addVertexWith2DPose(pose, right, bottom).setUv(uvRight, uvBottom).setColor(color);
            buffer.addVertexWith2DPose(pose, right, top).setUv(uvRight, uvTop).setColor(color);
        }
    }
}

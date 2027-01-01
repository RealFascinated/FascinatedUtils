package cc.fascinated.fascinatedutils.renderer.geometry;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix3x2fc;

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

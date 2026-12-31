package cc.fascinated.fascinatedutils.renderer.geometry.shape;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix3x2fc;

/**
 * Writes the packed vertices of a filled, ring-shaped or textured rounded rectangle.
 */
public abstract class RoundedRectGeometry {
    private static final float HALF_SIZE_STEPS_PER_UNIT = 8f;
    private static final float STROKE_STEPS_PER_UNIT = 64f;
    private static final float TEXCOORD_STEPS_PER_UNIT = 16384f;
    private final Matrix3x2fc pose;
    private final float left;
    private final float top;
    private final float right;
    private final float bottom;
    private final int colorTop;
    private final int colorBottom;
    private final float cornerRadius;
    private final int cornerMask;
    private final float ringStroke;
    private final float textureU0;
    private final float textureV0;
    private final float textureU1;
    private final float textureV1;

    protected RoundedRectGeometry(Matrix3x2fc pose, float left, float top, float right, float bottom, int colorTop, int colorBottom,
                                  float cornerRadius, int cornerMask, float ringStroke, float textureU0, float textureV0, float textureU1, float textureV1) {
        this.pose = pose;
        this.left = left;
        this.top = top;
        this.right = right;
        this.bottom = bottom;
        this.colorTop = colorTop;
        this.colorBottom = colorBottom;
        this.cornerRadius = cornerRadius;
        this.cornerMask = cornerMask;
        this.ringStroke = ringStroke;
        this.textureU0 = textureU0;
        this.textureV0 = textureV0;
        this.textureU1 = textureU1;
        this.textureV1 = textureV1;
    }

    /**
     * Emits this shape's vertices in draw order.
     *
     * @param buffer the target vertex buffer
     */
    public void buildVertices(VertexConsumer buffer) {
        float halfWidth = (right - left) * 0.5f;
        float halfHeight = (bottom - top) * 0.5f;
        int packedHalfWidth = Math.clamp(Math.round(halfWidth * HALF_SIZE_STEPS_PER_UNIT), 0, Short.MAX_VALUE);
        int packedHalfHeight = Math.clamp(Math.round(halfHeight * HALF_SIZE_STEPS_PER_UNIT), 0, Short.MAX_VALUE);
        boolean textured = isTextured();
        int packedStroke = Math.clamp(Math.round(ringStroke * STROKE_STEPS_PER_UNIT), 0, Short.MAX_VALUE);
        addVertex(buffer, textured, left, top, -halfWidth, -halfHeight, colorTop, packedHalfWidth, packedHalfHeight, packedStroke, textureU0, textureV0);
        addVertex(buffer, textured, left, bottom, -halfWidth, halfHeight, colorBottom, packedHalfWidth, packedHalfHeight, packedStroke, textureU0, textureV1);
        addVertex(buffer, textured, right, bottom, halfWidth, halfHeight, colorBottom, packedHalfWidth, packedHalfHeight, packedStroke, textureU1, textureV1);
        addVertex(buffer, textured, right, top, halfWidth, -halfHeight, colorTop, packedHalfWidth, packedHalfHeight, packedStroke, textureU1, textureV0);
    }

    private void addVertex(VertexConsumer buffer, boolean textured, float localX, float localY, float offsetX, float offsetY, int color, int packedHalfWidth, int packedHalfHeight, int packedStroke, float textureU, float textureV) {
        float screenX = pose.m00() * localX + pose.m10() * localY + pose.m20();
        float screenY = pose.m01() * localX + pose.m11() * localY + pose.m21();
        buffer.addVertex(screenX, screenY, cornerRadius).setUv(offsetX, offsetY).setColor(color).setUv1(packedHalfWidth, packedHalfHeight).setUv2(textured ? packedTexCoord(textureU) : cornerMask, textured ? packedTexCoord(textureV) : packedStroke);
    }

    private static int packedTexCoord(float coordinate) {
        return Math.clamp(Math.round(coordinate * TEXCOORD_STEPS_PER_UNIT), Short.MIN_VALUE, Short.MAX_VALUE);
    }

    protected abstract boolean isTextured();
}

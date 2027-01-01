package cc.fascinated.fascinatedutils.renderer.geometry.shape;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix3x2fc;

/**
 * Writes non-overlapping quads for the four sides of a rectangular border.
 */
public abstract class FrameGeometry {
    private final Matrix3x2fc pose;
    private final int left;
    private final int top;
    private final int right;
    private final int bottom;
    private final int thickness;
    private final int color;

    protected FrameGeometry(Matrix3x2fc pose, int left, int top, int right, int bottom, int thickness, int color) {
        this.pose = pose;
        this.left = left;
        this.top = top;
        this.right = right;
        this.bottom = bottom;
        this.thickness = thickness;
        this.color = color;
    }

    /**
     * Emits this shape's vertices in draw order.
     *
     * @param buffer the target vertex buffer
     */
    public void buildVertices(VertexConsumer buffer) {
        if (right - left <= 2 * thickness || bottom - top <= 2 * thickness) {
            addQuad(buffer, left, top, right, bottom);
            return;
        }
        addQuad(buffer, left, top, right, top + thickness);
        addQuad(buffer, left, bottom - thickness, right, bottom);
        addQuad(buffer, left, top + thickness, left + thickness, bottom - thickness);
        addQuad(buffer, right - thickness, top + thickness, right, bottom - thickness);
    }

    private void addQuad(VertexConsumer buffer, float quadLeft, float quadTop, float quadRight, float quadBottom) {
        buffer.addVertexWith2DPose(pose, quadLeft, quadTop).setColor(color);
        buffer.addVertexWith2DPose(pose, quadLeft, quadBottom).setColor(color);
        buffer.addVertexWith2DPose(pose, quadRight, quadBottom).setColor(color);
        buffer.addVertexWith2DPose(pose, quadRight, quadTop).setColor(color);
    }
}

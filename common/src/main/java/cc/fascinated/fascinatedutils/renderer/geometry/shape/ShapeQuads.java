package cc.fascinated.fascinatedutils.renderer.geometry.shape;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix3x2fc;

/**
 * Writes the quads that the shape geometries are built from.
 */
public class ShapeQuads {

    /**
     * Writes one axis-aligned quad as four vertices of one color, in the order left-top, left-bottom, right-bottom,
     * right-top.
     *
     * @param pose the pose every corner is transformed by
     * @param buffer the target vertex buffer
     * @param color packed ARGB written to every vertex
     * @param left the quad's left edge
     * @param top the quad's top edge
     * @param right the quad's right edge
     * @param bottom the quad's bottom edge
     */
    public static void addQuad(Matrix3x2fc pose, VertexConsumer buffer, int color, float left, float top, float right, float bottom) {
        buffer.addVertexWith2DPose(pose, left, top).setColor(color);
        buffer.addVertexWith2DPose(pose, left, bottom).setColor(color);
        buffer.addVertexWith2DPose(pose, right, bottom).setColor(color);
        buffer.addVertexWith2DPose(pose, right, top).setColor(color);
    }
}

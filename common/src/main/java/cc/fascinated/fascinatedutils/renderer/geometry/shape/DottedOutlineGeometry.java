package cc.fascinated.fascinatedutils.renderer.geometry.shape;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix3x2fc;

/**
 * Writes the quads forming a dotted rectangle.
 */
public abstract class DottedOutlineGeometry {
    private final Matrix3x2fc pose;
    private final int width;
    private final int height;
    private final int dotSize;
    private final int step;
    private final int color;

    protected DottedOutlineGeometry(Matrix3x2fc pose, int width, int height, int dotSize, int step, int color) {
        this.pose = pose;
        this.width = width;
        this.height = height;
        this.dotSize = Math.max(1, dotSize);
        this.step = Math.max(1, step);
        this.color = color;
    }

    /**
     * Emits this shape's vertices in draw order.
     *
     * @param buffer the target vertex buffer
     */
    public void buildVertices(VertexConsumer buffer) {
        int maxX = Math.max(0, width - dotSize);
        int maxY = Math.max(0, height - dotSize);
        for (int dotX = 0; dotX <= maxX; dotX += step) {
            addDot(buffer, dotX, 0);
            addDot(buffer, dotX, maxY);
        }
        for (int dotY = step; dotY < maxY; dotY += step) {
            addDot(buffer, 0, dotY);
            addDot(buffer, maxX, dotY);
        }
    }

    private void addDot(VertexConsumer buffer, int dotX, int dotY) {
        int dotRight = dotX + dotSize;
        int dotBottom = dotY + dotSize;
        buffer.addVertexWith2DPose(pose, dotX, dotY).setColor(color);
        buffer.addVertexWith2DPose(pose, dotX, dotBottom).setColor(color);
        buffer.addVertexWith2DPose(pose, dotRight, dotBottom).setColor(color);
        buffer.addVertexWith2DPose(pose, dotRight, dotY).setColor(color);
    }
}

package cc.fascinated.fascinatedutils.renderer.text.render;

import org.joml.Matrix3x2fc;
import org.joml.Matrix4f;

/**
 * Converts glyph poses to 4x4 matrices for the glyph vertex build. Glyphs of one text share a pose, so the matrix is built
 * once and reused until the pose changes. The cache is per thread so concurrent vertex builds never share a scratch matrix.
 */
public class GlyphPoseCache {
    private final ThreadLocal<Matrix4f> lastMatrix = ThreadLocal.withInitial(Matrix4f::new);
    // Last pose as m00, m01, m10, m11, m20, m21; NaN in the first slot marks an empty cache.
    private final ThreadLocal<float[]> lastPose = ThreadLocal.withInitial(() -> new float[]{Float.NaN, 0f, 0f, 0f, 0f, 0f});

    /**
     * Returns the 4x4 matrix of a glyph pose. The returned matrix is shared by the calling thread and is only valid until
     * the next call with a different pose.
     *
     * @param pose the 2D pose of the glyph
     * @return the pose as a 4x4 matrix, rebuilt only when it differs from the last pose on this thread
     */
    public Matrix4f matrixFor(Matrix3x2fc pose) {
        Matrix4f matrix = lastMatrix.get();
        float[] previous = lastPose.get();
        if (pose.m00() != previous[0] || pose.m01() != previous[1] || pose.m10() != previous[2] || pose.m11() != previous[3] || pose.m20() != previous[4] || pose.m21() != previous[5]) {
            matrix.identity().mul(pose);
            previous[0] = pose.m00();
            previous[1] = pose.m01();
            previous[2] = pose.m10();
            previous[3] = pose.m11();
            previous[4] = pose.m20();
            previous[5] = pose.m21();
        }
        return matrix;
    }
}

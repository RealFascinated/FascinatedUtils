package cc.fascinated.fascinatedutils.systems.turboentities;

import cc.fascinated.fascinatedutils.client.runtime.AlumiteRuntime;
import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Culls the back face of map item frames that face away from the camera, so the map is not submitted for drawing
 * when nothing can be seen of it.
 */
public class MapBackCulling {
    private static final float FACING_EPSILON = 0.01f;

    /**
     * Returns whether a map's frame should be cancelled because the map faces away from the camera.
     *
     * @param poseStack the pose of the map being rendered, whose last entry places the map in the world
     * @param showOnlyFrame whether vanilla draws only the frame, which is the only case culled here
     * @return true when the map's back face faces away from the camera and its render should be skipped
     */
    public boolean cullsMapBack(PoseStack poseStack, boolean showOnlyFrame) {
        if (!AlumiteRuntime.INSTANCE.getTurboEntities().isEnabled() || !showOnlyFrame) {
            return false;
        }

        PoseStack.Pose top = poseStack.last();
        Matrix4f matrix = top.pose();

        float mapRelX = matrix.m30();
        float mapRelY = matrix.m31();
        float mapRelZ = matrix.m32();

        Vector3f worldNormal = top.transformNormal(0f, 0f, 1f, new Vector3f());

        float dot = (mapRelX * worldNormal.x()) + (mapRelY * worldNormal.y()) + (mapRelZ * worldNormal.z());

        // Maps are counted with the item frames on purpose, so the item-frame counters include map back-face culls too.
        return AlumiteRuntime.INSTANCE.getTurboEntities().itemFrameCounters.cullIfFacingAway(dot, FACING_EPSILON);
    }
}

package cc.fascinated.fascinatedutils.systems.turboentities;

import cc.fascinated.fascinatedutils.client.runtime.AlumiteRuntime;
import cc.fascinated.fascinatedutils.common.culling.visibility.ShadowPass;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector4f;

/**
 * Culls sign text whose face points away from the camera, so the text is not submitted for drawing. The sign hooks check
 * {@link #isEnabled()} before they compute the face normal, so disabled culling costs nothing per sign face.
 */
public class SignBackCulling {
    private static final double FACING_EPSILON = 0.0;

    private final ShadowPass shadowPass = new ShadowPass();

    /**
     * Returns whether sign culling applies to the pass being rendered.
     *
     * @return true while turbo entities is enabled, except in the shadow pass, which does not look from the camera
     */
    public boolean isEnabled() {
        return AlumiteRuntime.INSTANCE.getTurboEntities().isEnabled() && !shadowPass.isActive();
    }

    /**
     * Returns whether a sign face's text should be cancelled because the face points away from the camera.
     *
     * @param faceNormal the world-space normal of the sign face, already transformed by the face's pose
     * @param signPos the position of the sign block
     * @param cameraPos the position of the camera
     * @return true when the sign face points away from the camera and its text should be skipped
     */
    public boolean cullsSignFace(Vector4f faceNormal, BlockPos signPos, Vec3 cameraPos) {
        double toCameraX = cameraPos.x - signPos.getX() - 0.5;
        double toCameraY = cameraPos.y - signPos.getY() - 0.5;
        double toCameraZ = cameraPos.z - signPos.getZ() - 0.5;

        double dot = toCameraX * faceNormal.x() + toCameraY * faceNormal.y() + toCameraZ * faceNormal.z();
        return AlumiteRuntime.INSTANCE.getTurboEntities().signCounters.cullIfFacingAway(dot, FACING_EPSILON);
    }
}

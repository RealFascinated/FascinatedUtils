package cc.fascinated.fascinatedutils.systems.turboentities;

import cc.fascinated.fascinatedutils.client.runtime.AlumiteRuntime;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

/**
 * Culls item frames whose face points away from the camera, so their contents are not submitted for drawing.
 */
public class ItemFrameBackCulling {
    private static final double FACING_EPSILON = 0.0;

    /**
     * Returns whether an item frame's render should be cancelled because its face points away from the camera.
     *
     * @param direction the direction the item frame faces
     * @param frameX the x position of the item frame
     * @param frameY the y position of the item frame
     * @param frameZ the z position of the item frame
     * @param cameraPos the position of the camera
     * @return true when the item frame faces away from the camera and its render should be skipped
     */
    public boolean cullsItemFrame(Direction direction, double frameX, double frameY, double frameZ, Vec3 cameraPos) {
        if (!AlumiteRuntime.INSTANCE.getTurboEntities().isEnabled()) {
            return false;
        }

        double toCameraX = cameraPos.x - frameX;
        double toCameraY = cameraPos.y - frameY;
        double toCameraZ = cameraPos.z - frameZ;
        double dot = toCameraX * direction.getStepX() + toCameraY * direction.getStepY() + toCameraZ * direction.getStepZ();
        return AlumiteRuntime.INSTANCE.getTurboEntities().itemFrameCounters.cullIfFacingAway(dot, FACING_EPSILON);
    }
}

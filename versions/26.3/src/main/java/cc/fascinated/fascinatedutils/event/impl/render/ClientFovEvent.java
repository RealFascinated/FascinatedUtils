package cc.fascinated.fascinatedutils.event.impl.render;

import lombok.Getter;
import lombok.experimental.Accessors;

/**
 * Carries the field of view computed by the game so listeners can adjust it.
 */
@Getter
@Accessors(fluent = true)
public class ClientFovEvent {
    private final float tickProgress;
    private final boolean changingFov;
    private final float vanillaFovDegrees;
    private float fovDegrees;

    /**
     * Create an FOV event carrying vanilla output before mod listeners run.
     *
     * @param tickProgress      partial tick the FOV was computed for
     * @param changingFov       whether the game's changing-FOV option was applied
     * @param vanillaFovDegrees FOV in degrees from vanilla before mod adjustment
     */
    public ClientFovEvent(float tickProgress, boolean changingFov, float vanillaFovDegrees) {
        this.tickProgress = tickProgress;
        this.changingFov = changingFov;
        this.vanillaFovDegrees = vanillaFovDegrees;
        this.fovDegrees = vanillaFovDegrees;
    }

    /**
     * Set the FOV in degrees that {@code GameRenderer#getFov} should return after listeners run.
     *
     * @param fovDegrees adjusted horizontal FOV in degrees
     */
    public void setFovDegrees(float fovDegrees) {
        this.fovDegrees = fovDegrees;
    }
}

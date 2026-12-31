package cc.fascinated.fascinatedutils.systems.hud.layout;

import cc.fascinated.fascinatedutils.gui.core.geometry.UiScale;
import lombok.experimental.UtilityClass;

@UtilityClass
public class HudLayoutCanvas {

    /**
     * Clamps a width or height to a safe finite range for HUD layout and anchor math.
     *
     * @param extent extent in UI pixels
     * @return clamped extent in UI pixels, at least {@code 1f}
     */
    public static float clampExtent(float extent) {
        if (!Float.isFinite(extent) || extent <= 0f) {
            return 1f;
        }
        return Math.min(extent, 8192f);
    }

    /**
     * Canvas width for the current frame in fixed scale-2 UI pixels.
     *
     * @param uiScale the scale the canvas is derived from
     * @return clamped UI canvas width
     */
    public static float width(UiScale uiScale) {
        return clampExtent(uiScale.uiWidth());
    }

    /**
     * Canvas height for the current frame in fixed scale-2 UI pixels.
     *
     * @param uiScale the scale the canvas is derived from
     * @return clamped UI canvas height
     */
    public static float height(UiScale uiScale) {
        return clampExtent(uiScale.uiHeight());
    }
}

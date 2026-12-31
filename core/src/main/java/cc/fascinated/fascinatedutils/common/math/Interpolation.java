package cc.fascinated.fascinatedutils.common.math;

/**
 * Interpolation for discrete UI quantities.
 */
public class Interpolation {
    /**
     * Interpolates between integer endpoints with the first step immediately after zero.
     *
     * @param fraction the interpolation fraction
     * @param start the starting value
     * @param end the ending value
     * @return the discrete interpolated value
     */
    public static int lerpDiscrete(float fraction, int start, int end) {
        return start + (int) Math.floor(fraction * (end - start - 1)) + (fraction > 0f ? 1 : 0);
    }

    /**
     * Eases a fraction out along a cubic curve that starts fast and settles at the end. Matches vanilla's
     * {@code Ease.outCubic} bit for bit so migrated animations keep their timing.
     *
     * @param fraction the progress from zero to one
     * @return the eased progress
     */
    public static float easeOutCubic(float fraction) {
        float remaining = 1.0f - fraction;
        return 1.0f - remaining * remaining * remaining;
    }

    /**
     * Eases a fraction out along a curve that overshoots one slightly before settling. Matches vanilla's
     * {@code Ease.outBack} bit for bit so migrated animations keep their timing.
     *
     * @param fraction the progress from zero to one
     * @return the eased progress, which can briefly exceed one
     */
    public static float easeOutBack(float fraction) {
        float shifted = fraction - 1.0f;
        return 1.0f + 2.70158f * (shifted * shifted * shifted) + 1.70158f * (shifted * shifted);
    }
}

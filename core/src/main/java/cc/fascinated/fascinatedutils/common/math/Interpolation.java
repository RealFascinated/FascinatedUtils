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
}

package cc.fascinated.fascinatedutils.common.math;

/**
 * Packs and interpolates 8-bit ARGB colour channels.
 */
public class Argb {
    /**
     * Packs the low eight bits of each channel into an ARGB colour.
     *
     * @param alpha the alpha channel
     * @param red the red channel
     * @param green the green channel
     * @param blue the blue channel
     * @return the packed colour
     */
    public static int color(int alpha, int red, int green, int blue) {
        return (alpha & 0xff) << 24 | (red & 0xff) << 16 | (green & 0xff) << 8 | (blue & 0xff);
    }

    /**
     * Extracts the red channel.
     *
     * @param color the packed colour
     * @return the red channel
     */
    public static int red(int color) {
        return color >>> 16 & 0xff;
    }

    /**
     * Extracts the green channel.
     *
     * @param color the packed colour
     * @return the green channel
     */
    public static int green(int color) {
        return color >>> 8 & 0xff;
    }

    /**
     * Extracts the blue channel.
     *
     * @param color the packed colour
     * @return the blue channel
     */
    public static int blue(int color) {
        return color & 0xff;
    }

    /**
     * Clears the alpha channel.
     *
     * @param color the packed colour
     * @return the packed colour with zero alpha
     */
    public static int transparent(int color) {
        return color & 0xffffff;
    }

    /**
     * Interpolates each packed channel in sRGB space using floor rounding.
     *
     * @param fraction the interpolation fraction
     * @param start the starting colour
     * @param end the ending colour
     * @return the interpolated packed colour
     */
    public static int srgbLerp(float fraction, int start, int end) {
        return color(
                interpolateChannel(fraction, start >>> 24, end >>> 24),
                interpolateChannel(fraction, red(start), red(end)),
                interpolateChannel(fraction, green(start), green(end)),
                interpolateChannel(fraction, blue(start), blue(end))
        );
    }

    private static int interpolateChannel(float fraction, int start, int end) {
        return start + (int) Math.floor(fraction * (end - start));
    }

    /**
     * Converts HSV to packed RGB using truncation to eight bits per channel.
     *
     * @param hue the hue, expressed in turns
     * @param saturation the saturation fraction
     * @param value the value fraction
     * @return the packed RGB colour with zero alpha
     * @throws RuntimeException if the hue maps to a negative sector
     */
    public static int hsvToRgb(float hue, float saturation, float value) {
        float hueSteps = hue * 6f;
        int wholeSteps = (int) hueSteps;
        int sector = wholeSteps % 6;
        // Taken from the unwrapped step, so a full turn (hue 1) is red again.
        float fraction = hueSteps - wholeSteps;
        float low = value * (1f - saturation);
        float falling = value * (1f - fraction * saturation);
        float rising = value * (1f - (1f - fraction) * saturation);

        return switch (sector) {
            case 0 -> packRgb(value, rising, low);
            case 1 -> packRgb(falling, value, low);
            case 2 -> packRgb(low, value, rising);
            case 3 -> packRgb(low, falling, value);
            case 4 -> packRgb(rising, low, value);
            case 5 -> packRgb(value, low, falling);
            default -> throw new RuntimeException("Something went wrong when converting from HSV to RGB. Input was " + hue + ", " + saturation + ", " + value);
        };
    }

    private static int packRgb(float red, float green, float blue) {
        return color(0, toChannel(red), toChannel(green), toChannel(blue));
    }

    private static int toChannel(float channel) {
        return Math.clamp((int) (channel * 255f), 0, 255);
    }
}

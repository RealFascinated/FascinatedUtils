package cc.fascinated.fascinatedutils.common.color;

import lombok.experimental.UtilityClass;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;

@UtilityClass
public class Colors {

    public static final int GOOD_COLOR = 0x00E676;
    public static final int WARNING_COLOR = 0xD6CD30;
    public static final int BAD_COLOR = 0xE53935;
    public static final int GREY_COLOR = 0x535353;
    private static final char[] HEX_DIGITS = "0123456789ABCDEF".toCharArray();

    /**
     * Resolves a packed RGB color on the good→warning→bad gradient for a given percentage.
     *
     * @param percentGood fraction of maximum, clamped to the inclusive unit interval; 1.0 = good (green), 0.0 = bad (red)
     * @param reversed    reverse the color scheme
     * @return RGB in the least significant 24 bits (alpha bits clear)
     */
    public static int getGoodBadColor(float percentGood, boolean reversed) {
        if (reversed) {
            percentGood = 1f - percentGood;
        }
        float clamped = Mth.clamp(percentGood, 0f, 1f);
        float eased = clamped * clamped * (3f - 2f * clamped);
        if (eased <= 0.5f) {
            return ARGB.transparent(ARGB.srgbLerp(2f * eased, BAD_COLOR, WARNING_COLOR));
        }
        return ARGB.transparent(ARGB.srgbLerp(2f * (eased - 0.5f), WARNING_COLOR, GOOD_COLOR));
    }

    /**
     * Formats the RGB channels of a packed ARGB value as a hex string; alpha is not included.
     *
     * @param argbColor packed ARGB color
     * @return a {@code #RRGGBB} string in English locale
     */
    public static String rgbHex(int argbColor) {
        int rgb = argbColor & 0xFFFFFF;
        char[] hexChars = new char[7];
        hexChars[0] = '#';
        for (int index = 6; index >= 1; index--) {
            hexChars[index] = HEX_DIGITS[rgb & 0xF];
            rgb >>>= 4;
        }
        return new String(hexChars);
    }
}

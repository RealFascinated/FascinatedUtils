package cc.fascinated.fascinatedutils.common.math;

import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrowsExactly;

class VanillaMathParityTest {
    private static final float[] EDGE_VALUES = {
            -1f, -0f, 0f, Float.MIN_VALUE, 1f / 6f,
            0.5f, Math.nextDown(1f), 1f, Math.nextUp(1f), Float.MAX_VALUE, Float.POSITIVE_INFINITY, Float.NaN
    };

    @Test
    void packedColorsAndInterpolationMatchVanilla() {
        Random random = new Random(26_003);
        for (int sample = 0; sample < 10_000; sample++) {
            int start = random.nextInt();
            int end = random.nextInt();
            assertEquals(ARGB.red(start), Argb.red(start));
            assertEquals(ARGB.green(start), Argb.green(start));
            assertEquals(ARGB.blue(start), Argb.blue(start));
            assertEquals(ARGB.transparent(start), Argb.transparent(start));
            assertEquals(ARGB.color(start, end, ~start, ~end), Argb.color(start, end, ~start, ~end));

            assertInterpolationParity(random.nextFloat(), start, end);
            assertInterpolationParity(Float.intBitsToFloat(random.nextInt()), start, end);
        }

        for (float fraction : EDGE_VALUES) {
            assertInterpolationParity(fraction, 0, 182);
            assertInterpolationParity(fraction, 182, 0);
            assertInterpolationParity(fraction, Integer.MIN_VALUE, Integer.MAX_VALUE);
        }
        assertInterpolationParity(Float.NEGATIVE_INFINITY, 0, 182);
        assertInterpolationParity(-Float.MAX_VALUE, 0, 182);
    }

    @Test
    void hsvConversionMatchesVanilla() {
        Random random = new Random(26_003);
        for (int sample = 0; sample < 10_000; sample++) {
            assertHsvParity(random.nextFloat(), random.nextFloat(), random.nextFloat());
        }

        for (float hue : EDGE_VALUES) {
            for (float saturation : EDGE_VALUES) {
                for (float value : EDGE_VALUES) {
                    assertHsvParity(hue, saturation, value);
                }
            }
        }

        for (float hue : new float[]{-0.25f, -Float.MAX_VALUE, Float.NEGATIVE_INFINITY}) {
            RuntimeException vanilla = assertThrowsExactly(RuntimeException.class, () -> Mth.hsvToRgb(hue, 1f, 1f));
            RuntimeException actual = assertThrowsExactly(RuntimeException.class, () -> Argb.hsvToRgb(hue, 1f, 1f));
            assertEquals(vanilla.getMessage(), actual.getMessage());
        }
    }

    private void assertHsvParity(float hue, float saturation, float value) {
        assertEquals(Mth.hsvToRgb(hue, saturation, value), Argb.hsvToRgb(hue, saturation, value));
    }

    private void assertInterpolationParity(float fraction, int start, int end) {
        assertEquals(ARGB.srgbLerp(fraction, start, end), Argb.srgbLerp(fraction, start, end));
        assertEquals(Mth.lerpDiscrete(fraction, start, end), Interpolation.lerpDiscrete(fraction, start, end));
    }
}
